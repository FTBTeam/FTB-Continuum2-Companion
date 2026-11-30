package dev.ftb.mods.ftbcontinuum2companion.dino;

import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class BoneWhistleCalls {
    private static final int GIVE_UP_TICKS = 1200;
    private static final int SEARCH_RADIUS = 4;
    private static final int SEARCH_HEIGHT = 2;
    private static final int MIN_DISTANCE = 2;

    private static final TicketType<ChunkPos> TICKET =
            TicketType.create("continuum2_bone_whistle", Comparator.comparingLong(ChunkPos::toLong), GIVE_UP_TICKS);

    private record Pending(UUID mount, UUID player, ResourceKey<Level> dimension, ChunkPos chunk, long deadline) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    public record Result(int called, int noRoom) {}

    private BoneWhistleCalls() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BoneWhistleCalls::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(BoneWhistleCalls::onEntityLeave);
        NeoForge.EVENT_BUS.addListener(BoneWhistleCalls::onEnteringSection);
        NeoForge.EVENT_BUS.addListener(BoneWhistleCalls::onTame);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, BoneWhistleCalls::onServerTick);
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> PENDING.clear());
    }

    public static Result call(ServerLevel origin, ServerPlayer player) {
        int called = 0;
        int noRoom = 0;
        for (ServerLevel level : origin.getServer().getAllLevels()) {
            if (!sameEra(origin, level)) {
                continue;
            }
            long deadline = level.getGameTime() + GIVE_UP_TICKS;
            for (Mob mount : level.getEntities(EntityTypeTest.forClass(Mob.class), m -> canCall(m, player))) {
                if (!level.isPositionEntityTicking(mount.blockPosition())) {
                    if (!isPending(mount.getUUID())) {
                        queue(level, mount.getUUID(), player, mount.chunkPosition(), deadline);
                    }
                    called++;
                } else if (summon(mount, player)) {
                    called++;
                } else {
                    noRoom++;
                }
            }
            for (ParkedMounts.Parked parked :
                    ParkedMounts.get(level.getServer()).ownedBy(player.getUUID(), level.dimension())) {
                if (level.getEntity(parked.mount()) != null || isPending(parked.mount())) {
                    continue;
                }
                queue(level, parked.mount(), player, parked.chunk(), deadline);
                called++;
            }
        }
        return new Result(called, noRoom);
    }

    private static boolean sameEra(Level a, Level b) {
        if (a == b) {
            return true;
        }
        String era = EraChecks.eraOf(a);
        return era != null && Objects.equals(era, EraChecks.eraOf(b));
    }

    private static void queue(ServerLevel level, UUID mount, ServerPlayer player, ChunkPos chunk, long deadline) {
        level.getChunkSource().addRegionTicket(TICKET, chunk, 2, chunk);
        PENDING.add(new Pending(mount, player.getUUID(), level.dimension(), chunk, deadline));
    }

    private static boolean canCall(Mob mount, ServerPlayer player) {
        return mount.isAlive()
                && mount instanceof OwnableEntity owned
                && player.getUUID().equals(owned.getOwnerUUID())
                && !mount.isVehicle()
                && !mount.isLeashed()
                && !(mount instanceof TamableAnimal tamable && tamable.isOrderedToSit());
    }

    private static boolean isPending(UUID mount) {
        return PENDING.stream().anyMatch(pending -> pending.mount().equals(mount));
    }

    private static boolean summon(Mob mount, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        PathfindingContext context = pathContext(level, mount);
        if (context == null) {
            return false;
        }
        BlockPos origin = player.blockPosition();
        BlockPos spot = null;
        for (BlockPos pos : BlockPos.withinManhattan(origin, SEARCH_RADIUS, SEARCH_HEIGHT, SEARCH_RADIUS)) {
            if (Math.abs(pos.getX() - origin.getX()) < MIN_DISTANCE
                    && Math.abs(pos.getZ() - origin.getZ()) < MIN_DISTANCE) {
                continue;
            }
            if (canStandAt(level, context, mount, pos)) {
                spot = pos.immutable();
                break;
            }
        }
        if (spot == null) {
            return false;
        }
        double x = spot.getX() + 0.5;
        double z = spot.getZ() + 0.5;
        float yaw = (float) (Mth.atan2(player.getZ() - z, player.getX() - x) * Mth.RAD_TO_DEG) - 90.0F;
        if (mount.level() != level) {
            mount.stopRiding();
            Entity moved = mount.changeDimension(new DimensionTransition(
                    level, new Vec3(x, spot.getY(), z), Vec3.ZERO, yaw, 0.0F, DimensionTransition.DO_NOTHING));
            if (!(moved instanceof Mob arrived)) {
                return false;
            }
            mount = arrived;
        }
        mount.stopRiding();
        mount.moveTo(x, spot.getY(), z, yaw, 0.0F);
        mount.setYHeadRot(yaw);
        mount.setYBodyRot(yaw);
        mount.getNavigation().stop();
        mount.resetFallDistance();
        resync(mount);
        mount.playAmbientSound();
        return true;
    }

    @Nullable
    private static PathfindingContext pathContext(ServerLevel level, Mob mount) {
        if (mount.level() == level) {
            return new PathfindingContext(level, mount);
        }
        return mount.getType().create(level) instanceof Mob probe ? new PathfindingContext(level, probe) : null;
    }

    private static void resync(Mob mount) {
        if (mount.level() instanceof ServerLevel level) {
            ServerChunkCache chunks = level.getChunkSource();
            chunks.removeEntity(mount);
            chunks.addEntity(mount);
        }
    }

    private static boolean canStandAt(Level level, PathfindingContext context, Mob mount, BlockPos pos) {
        if (WalkNodeEvaluator.getPathTypeStatic(context, pos.mutable()) != PathType.WALKABLE) {
            return false;
        }
        if (level.getBlockState(pos.below()).getBlock() instanceof LeavesBlock) {
            return false;
        }
        return level.noCollision(
                mount, mount.getDimensions(mount.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)));
    }

    public static void record(Mob mount) {
        if (!(mount.level() instanceof ServerLevel level) || !(mount instanceof OwnableEntity owned)) {
            return;
        }
        ParkedMounts parked = ParkedMounts.get(level.getServer());
        UUID owner = owned.getOwnerUUID();
        if (owner != null) {
            parked.park(new ParkedMounts.Parked(mount.getUUID(), owner, level.dimension(), mount.chunkPosition()));
        } else {
            parked.forget(mount.getUUID());
        }
    }

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Mob mount && mount instanceof OwnableEntity) {
            record(mount);
        }
    }

    private static void onTame(AnimalTameEvent event) {
        if (!event.isCanceled() && event.getAnimal() instanceof OwnableEntity) {
            event.getAnimal().getServer().execute(() -> record(event.getAnimal()));
        }
    }

    private static void onEnteringSection(EntityEvent.EnteringSection event) {
        if (event.didChunkChange() && event.getEntity() instanceof Mob mount && mount instanceof OwnableEntity) {
            record(mount);
        }
    }

    private static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()
                || !(event.getEntity() instanceof Mob mount)
                || !(mount instanceof OwnableEntity)) {
            return;
        }
        Entity.RemovalReason reason = mount.getRemovalReason();
        if (reason != null && reason.shouldDestroy()) {
            ParkedMounts.get(mount.getServer()).forget(mount.getUUID());
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        Iterator<Pending> iterator = PENDING.iterator();
        while (iterator.hasNext()) {
            Pending pending = iterator.next();
            ServerLevel level = server.getLevel(pending.dimension());
            if (level == null) {
                iterator.remove();
                continue;
            }
            boolean loaded = entitiesLoaded(level, pending.chunk());
            if (level.getEntity(pending.mount()) instanceof Mob mount
                    && loaded
                    && level.isPositionEntityTicking(mount.blockPosition())) {
                iterator.remove();
                ServerPlayer player = server.getPlayerList().getPlayer(pending.player());
                if (player != null
                        && sameEra(player.level(), level)
                        && canCall(mount, player)
                        && !summon(mount, player)) {
                    player.displayClientMessage(
                            Component.translatable("continuum2.bone_whistle.no_room")
                                    .withStyle(ChatFormatting.RED),
                            true);
                }
                level.getChunkSource().removeRegionTicket(TICKET, pending.chunk(), 2, pending.chunk());
            } else if (loaded && level.getEntity(pending.mount()) == null) {
                iterator.remove();
                ParkedMounts.get(server).forget(pending.mount());
                level.getChunkSource().removeRegionTicket(TICKET, pending.chunk(), 2, pending.chunk());
            } else if (level.getGameTime() > pending.deadline()) {
                iterator.remove();
                level.getChunkSource().removeRegionTicket(TICKET, pending.chunk(), 2, pending.chunk());
            }
        }
    }

    private static boolean entitiesLoaded(ServerLevel level, ChunkPos chunk) {
        return level.areEntitiesLoaded(chunk.toLong()) && level.isPositionEntityTicking(chunk.getWorldPosition());
    }
}
