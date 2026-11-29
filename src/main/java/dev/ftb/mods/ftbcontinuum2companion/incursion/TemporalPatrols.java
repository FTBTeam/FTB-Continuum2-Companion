package dev.ftb.mods.ftbcontinuum2companion.incursion;

import com.breakinblocks.neosync.api.event.PlayerSyncEvents;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.drone.DroneEvents;
import dev.ftb.mods.ftbcontinuum2companion.robot.Robots;
import dev.ftb.mods.ftbcontinuum2companion.timevault.menu.TimeVaultMenu;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

public final class TemporalPatrols {
    static final String TAG = "continuum2_patrol";
    private static final String TAG_PREFIX = "continuum2_patrol_";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String OPT_OUT = "continuum2_patrol_opt_out";
    private static final String LAST_TEMPORAL = "continuum2_last_temporal_action";
    private static final ResourceLocation RIFT = ResourceLocation.fromNamespaceAndPath("ftb", "lore/rift");
    private static final ResourceLocation FIRST_INCURSION =
            ResourceLocation.fromNamespaceAndPath("ftb", "lore/first_incursion");
    private static final String[] READINGS = {
        "lore/reading_2", "lore/reading_3", "lore/reading_4", "lore/reading_5", "lore/reading_6", "lore/reading_7"
    };
    private static final Map<ResourceKey<Level>, String> ERAS = Map.of(
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("ftb", "modern")),
            "modern",
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("ftb", "prehistoric")),
            "prehistoric");
    private static final int ARRIVAL_INTERVAL = 30;
    private static final int ANNOUNCE_RADIUS = 32;

    private static final Map<UUID, Patrol> PATROLS = new HashMap<>();
    private static final Map<UUID, Integer> PLAY_SECONDS = new HashMap<>();
    private static boolean tempad;

    private TemporalPatrols() {}

    public static void init() {
        tempad = ModList.get().isLoaded("tempad");
        if (tempad) {
            TempadDoors.init();
        }
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onReload);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onCommands);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onServerTick);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onJoin);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onDeath);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onDrops);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onGriefing);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onInteract);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onLogout);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onContainerOpen);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onSync);
        NeoForge.EVENT_BUS.addListener(TemporalPatrols::onStopping);
    }

    private static void onReload(AddReloadListenerEvent event) {
        event.addListener(new PatrolRosters());
    }

    private static void onStopping(ServerStoppingEvent event) {
        for (Patrol patrol : new ArrayList<>(PATROLS.values())) {
            end(event.getServer(), patrol, false);
        }
        PATROLS.clear();
        PLAY_SECONDS.clear();
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 == 0) {
            secondTick(server);
        }
        for (Patrol patrol : new ArrayList<>(PATROLS.values())) {
            tickPatrol(server, patrol);
        }
    }

    private static void secondTick(MinecraftServer server) {
        PatrolData data = PatrolData.get(server);
        Set<UUID> teams = new HashSet<>();
        int rollSeconds = CompanionConfig.patrolRollMinutes() * 60;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            teams.add(teamOf(player));
            int seconds = PLAY_SECONDS.merge(player.getUUID(), 1, Integer::sum);
            if (seconds >= rollSeconds) {
                PLAY_SECONDS.put(player.getUUID(), 0);
                roll(server, player);
            }
        }
        teams.forEach(data::tickTeam);
    }

    private static void roll(MinecraftServer server, ServerPlayer player) {
        if (!eligible(server, player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }
        boolean patrolOk = CompanionConfig.patrolEnabled() && ERAS.containsKey(level.dimension());
        boolean droneOk = DroneEvents.enabled() && DroneEvents.allowedIn(player);
        boolean swarmOk = VariantSwarms.enabled() && ERAS.containsKey(level.dimension());
        if (droneOk) {
            DroneEvents.naturalSpawn(player, pos -> claimed(level, pos) || SpawnWards.warded(level, pos));
        }
        Robots.naturalSpawn(
                player,
                id -> hasAdvancement(server, player, id),
                pos -> claimed(level, pos) || SpawnWards.warded(level, pos));
        List<String> kinds = new ArrayList<>();
        if (patrolOk) {
            kinds.add("patrol");
        }
        if (droneOk) {
            kinds.add("drone");
        }
        if (swarmOk) {
            kinds.add("swarm");
        }
        if (kinds.isEmpty()) {
            return;
        }
        UUID team = teamOf(player);
        String kind = kinds.get(player.getRandom().nextInt(kinds.size()));
        long cooldown =
                (kind.equals("drone") ? DroneEvents.cooldownMinutes() : CompanionConfig.patrolCooldownMinutes()) * 60L;
        if (!PatrolData.get(server).cooledDown(team, cooldown)) {
            return;
        }
        if (player.getRandom().nextDouble() >= chance(server, player)) {
            return;
        }
        boolean warded = SpawnWards.warded(level, player.blockPosition());
        switch (kind) {
            case "drone" -> {
                if (!warded
                        && DroneEvents.start(
                                server,
                                player,
                                team,
                                id -> hasAdvancement(server, player, id),
                                pos -> claimed(level, pos) || SpawnWards.warded(level, pos))) {
                    PatrolData.get(server).markEnded(team);
                }
            }
            case "swarm" -> {
                if (!warded && VariantSwarms.start(server, player, false)) {
                    PatrolData.get(server).markEnded(team);
                }
            }
            default -> start(server, player, false);
        }
    }

    static double chance(MinecraftServer server, ServerPlayer player) {
        long window = CompanionConfig.patrolTemporalWindowMinutes() * 1200L;
        long last = player.getPersistentData().getLong(LAST_TEMPORAL);
        if (last > 0 && player.serverLevel().getGameTime() - last <= window) {
            return CompanionConfig.patrolTemporalChance();
        }
        double scaled = CompanionConfig.patrolBaseChance()
                * (1.0 + CompanionConfig.patrolReadingBonus() * readingsBeyondFirst(server, player));
        return Math.min(CompanionConfig.patrolMaxChance(), scaled);
    }

    private static int readingsBeyondFirst(MinecraftServer server, ServerPlayer player) {
        int count = 0;
        for (String path : READINGS) {
            if (hasAdvancement(server, player, ResourceLocation.fromNamespaceAndPath("ftb", path))) {
                count++;
            }
        }
        return count;
    }

    private static boolean eligible(MinecraftServer server, ServerPlayer player) {
        GameType mode = player.gameMode.getGameModeForPlayer();
        if (!player.isAlive() || (mode != GameType.SURVIVAL && mode != GameType.ADVENTURE)) {
            return false;
        }
        if (player.getPersistentData().getBoolean(OPT_OUT) || !hasAdvancement(server, player, RIFT)) {
            return false;
        }
        return !PATROLS.containsKey(teamOf(player));
    }

    static boolean start(MinecraftServer server, ServerPlayer target, boolean forced) {
        UUID team = teamOf(target);
        if (PATROLS.containsKey(team)) {
            return false;
        }
        String era = ERAS.get(target.level().dimension());
        if (era == null) {
            return false;
        }
        ServerLevel level = target.serverLevel();
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        boolean peaceful = false;
        List<EntityType<?>> mobs = List.of();
        if (!peaceful) {
            PatrolRosters.Roster roster = PatrolRosters.forEra(era).orElse(null);
            if (roster == null) {
                return false;
            }
            mobs = roster.pick(
                    target.getRandom(),
                    entry -> entry.advancement() == null || hasAdvancement(server, target, entry.advancement()));
            if (mobs.isEmpty()) {
                return false;
            }
        }
        if (!forced && SpawnWards.warded(level, target.blockPosition())) {
            return false;
        }
        Vec3 spot = findDoorSpot(level, target, forced);
        if (spot == null) {
            return false;
        }
        float yaw = (float) (Mth.atan2(target.getZ() - spot.z, target.getX() - spot.x) * Mth.RAD_TO_DEG) - 90.0F;
        Patrol patrol = new Patrol(UUID.randomUUID(), target.getUUID(), team, level.dimension(), era, spot, peaceful);
        patrol.pending.addAll(mobs);
        patrol.startTick = server.getTickCount();
        patrol.nextArrival = server.getTickCount() + 40;
        if (tempad) {
            patrol.door = TempadDoors.open(level, spot, yaw).getUUID();
        } else {
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.PORTAL_TRIGGER, SoundSource.HOSTILE, 0.8F, 1.4F);
        }
        if (peaceful) {
            Interaction seal = EntityType.INTERACTION.create(level);
            if (seal != null) {
                seal.moveTo(spot.x, spot.y, spot.z);
                seal.addTag(TAG);
                seal.addTag(TAG_PREFIX + patrol.id);
                level.addFreshEntity(seal);
                patrol.seal = seal.getUUID();
            }
        }
        PATROLS.put(team, patrol);
        Component line = Component.translatable("ftb.temporal_patrol.arrived").withStyle(ChatFormatting.DARK_AQUA);
        for (ServerPlayer nearby : level.players()) {
            if (nearby == target || nearby.distanceToSqr(target) <= ANNOUNCE_RADIUS * ANNOUNCE_RADIUS) {
                nearby.sendSystemMessage(line);
            }
        }
        if (peaceful) {
            target.sendSystemMessage(
                    Component.translatable("ftb.temporal_patrol.peaceful").withStyle(ChatFormatting.GRAY));
        }
        LOGGER.info(
                "Temporal Patrol started for {} in {} ({} mobs{}){}",
                target.getScoreboardName(),
                era,
                mobs.size(),
                peaceful ? ", peaceful" : "",
                forced ? " by command" : "");
        return true;
    }

    static boolean tempad() {
        return tempad;
    }

    static Vec3 findDoorSpot(ServerLevel level, ServerPlayer target, boolean forced) {
        RandomSource random = target.getRandom();
        Vec3 eye = target.getEyePosition();
        for (int attempt = 0; attempt < 48; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 8.0 + random.nextDouble() * 8.0;
            int x = Mth.floor(target.getX() + Math.cos(angle) * distance);
            int z = Mth.floor(target.getZ() + Math.sin(angle) * distance);
            for (int dy = 4; dy >= -6; dy--) {
                BlockPos ground = BlockPos.containing(x, target.getY() + dy, z);
                if (!fits(level, ground)) {
                    continue;
                }
                if (claimed(level, ground) || (!forced && SpawnWards.warded(level, ground.above()))) {
                    break;
                }
                Vec3 spot = Vec3.atBottomCenterOf(ground.above());
                HitResult hit = level.clip(new ClipContext(
                        eye, spot.add(0, 1.0, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
                if (hit.getType() == HitResult.Type.MISS) {
                    return spot;
                }
                break;
            }
        }
        return null;
    }

    private static boolean fits(ServerLevel level, BlockPos ground) {
        if (!level.getBlockState(ground).isFaceSturdy(level, ground, net.minecraft.core.Direction.UP)) {
            return false;
        }
        for (int dy = 1; dy <= 3; dy++) {
            BlockPos a = ground.above(dy);
            if (!level.getBlockState(a).getCollisionShape(level, a).isEmpty()
                    || !level.getBlockState(a.east())
                            .getCollisionShape(level, a.east())
                            .isEmpty()) {
                return false;
            }
        }
        return level.getFluidState(ground.above()).isEmpty();
    }

    private static boolean claimed(ServerLevel level, BlockPos pos) {
        if (!ModList.get().isLoaded("ftbchunks") || !FTBChunksAPI.api().isManagerLoaded()) {
            return false;
        }
        return FTBChunksAPI.api()
                        .getManager()
                        .getChunk(new ChunkDimPos(level.dimension(), pos.getX() >> 4, pos.getZ() >> 4))
                != null;
    }

    private static void tickPatrol(MinecraftServer server, Patrol patrol) {
        ServerLevel level = server.getLevel(patrol.dimension);
        ServerPlayer target = server.getPlayerList().getPlayer(patrol.target);
        int end = CompanionConfig.patrolEndDistance();
        if (level == null
                || target == null
                || target.level() != level
                || target.position().distanceToSqr(patrol.spot) > (double) end * end
                || server.getTickCount() - patrol.startTick > CompanionConfig.patrolTimeoutSeconds() * 20) {
            end(server, patrol, false);
            return;
        }
        int now = server.getTickCount();
        if (patrol.peaceful) {
            if (now % 20 == 0) {
                ambience(level, patrol);
            }
            if (now - patrol.startTick > CompanionConfig.patrolSealSeconds() * 20) {
                end(server, patrol, false);
            }
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            end(server, patrol, false);
            return;
        }
        if (!patrol.pending.isEmpty()) {
            if (now >= patrol.nextArrival) {
                arrive(level, target, patrol, patrol.pending.removeFirst());
                patrol.nextArrival = now + ARRIVAL_INTERVAL;
            }
            return;
        }
        if (patrol.door != null && now >= patrol.nextArrival) {
            Entity door = level.getEntity(patrol.door);
            if (door != null) {
                door.discard();
            }
            patrol.door = null;
        }
        if (patrol.alive.isEmpty() && patrol.spawned > 0) {
            payout(server, level, patrol, patrol.lastDeath != null ? patrol.lastDeath : patrol.spot);
        }
    }

    private static void arrive(ServerLevel level, ServerPlayer target, Patrol patrol, EntityType<?> type) {
        Entity entity = type.create(level);
        if (entity == null) {
            return;
        }
        RandomSource random = level.getRandom();
        entity.moveTo(
                patrol.spot.x + random.nextDouble() - 0.5,
                patrol.spot.y,
                patrol.spot.z + random.nextDouble() - 0.5,
                random.nextFloat() * 360.0F,
                0.0F);
        entity.addTag(TAG);
        entity.addTag(TAG_PREFIX + patrol.id);
        if (entity instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, null);
            mob.setPersistenceRequired();
            mob.setTarget(target);
        }
        if (level.addFreshEntity(entity)) {
            patrol.alive.add(entity.getUUID());
            patrol.spawned++;
            level.sendParticles(
                    ParticleTypes.REVERSE_PORTAL,
                    patrol.spot.x,
                    patrol.spot.y + 1.0,
                    patrol.spot.z,
                    30,
                    0.4,
                    0.8,
                    0.4,
                    0.05);
        }
    }

    private static void ambience(ServerLevel level, Patrol patrol) {
        Vec3 spot = patrol.spot;
        if ("modern".equals(patrol.era)) {
            level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.6F, 0.7F);
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, spot.x, spot.y + 1.0, spot.z, 12, 0.6, 0.9, 0.6, 0.02);
        } else {
            level.playSound(
                    null, spot.x, spot.y, spot.z, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.HOSTILE, 0.6F, 0.6F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y + 1.0, spot.z, 16, 0.5, 0.9, 0.5, 0.1);
        }
    }

    private static void payout(MinecraftServer server, ServerLevel level, Patrol patrol, Vec3 at) {
        ResourceKey<LootTable> key = ResourceKey.create(
                Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("ftb", "temporal_patrol/" + patrol.era));
        LootTable table = server.reloadableRegistries().getLootTable(key);
        ServerPlayer target = server.getPlayerList().getPlayer(patrol.target);
        LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, at);
        if (target != null) {
            params.withLuck(target.getLuck());
        }
        for (ItemStack stack : table.getRandomItems(params.create(LootContextParamSets.CHEST))) {
            ItemEntity item = new ItemEntity(level, at.x, at.y + 0.5, at.z, stack);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(at) <= ANNOUNCE_RADIUS * ANNOUNCE_RADIUS) {
                award(server, player, FIRST_INCURSION, "survived");
            }
        }
        end(server, patrol, true);
    }

    private static void end(MinecraftServer server, Patrol patrol, boolean paid) {
        PATROLS.remove(patrol.team);
        ServerLevel level = server.getLevel(patrol.dimension);
        if (level != null) {
            for (UUID id : patrol.alive) {
                Entity entity = level.getEntity(id);
                if (entity != null) {
                    entity.discard();
                }
            }
            for (UUID id : new UUID[] {patrol.door, patrol.seal}) {
                if (id != null) {
                    Entity entity = level.getEntity(id);
                    if (entity != null) {
                        entity.discard();
                    }
                }
            }
        }
        PatrolData.get(server).markEnded(patrol.team);
        LOGGER.info("Temporal Patrol {} ended{}", patrol.id, paid ? " with its reward" : " with no reward");
    }

    private static void onJoin(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (event.getLevel().isClientSide()
                || !event.loadedFromDisk()
                || !entity.getTags().contains(TAG)) {
            return;
        }
        for (Patrol patrol : PATROLS.values()) {
            if (entity.getTags().contains(TAG_PREFIX + patrol.id)) {
                return;
            }
        }
        event.setCanceled(true);
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !entity.getTags().contains(TAG)) {
            return;
        }
        for (Patrol patrol : PATROLS.values()) {
            if (patrol.alive.remove(entity.getUUID())) {
                patrol.lastDeath = entity.position();
                return;
            }
        }
    }

    private static void onDrops(LivingDropsEvent event) {
        if (event.getEntity().getTags().contains(TAG)) {
            event.setCanceled(true);
        }
    }

    private static void onGriefing(EntityMobGriefingEvent event) {
        if (event.getEntity() != null && event.getEntity().getTags().contains(TAG)) {
            event.setCanGrief(false);
        }
    }

    private static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !(event.getTarget() instanceof Interaction seal)) {
            return;
        }
        for (Patrol patrol : new ArrayList<>(PATROLS.values())) {
            if (seal.getUUID().equals(patrol.seal)) {
                MinecraftServer server = event.getEntity().getServer();
                ServerLevel level = server.getLevel(patrol.dimension);
                if (level != null) {
                    level.playSound(
                            null,
                            patrol.spot.x,
                            patrol.spot.y,
                            patrol.spot.z,
                            SoundEvents.BEACON_DEACTIVATE,
                            SoundSource.PLAYERS,
                            1.0F,
                            1.2F);
                    payout(server, level, patrol, patrol.spot);
                }
                event.setCanceled(true);
                return;
            }
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        PLAY_SECONDS.remove(event.getEntity().getUUID());
    }

    private static void onContainerOpen(PlayerContainerEvent.Open event) {
        if (event.getContainer() instanceof TimeVaultMenu && event.getEntity() instanceof ServerPlayer player) {
            markTemporal(player);
        }
    }

    private static void onSync(PlayerSyncEvents.StopSyncing event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            markTemporal(player);
        }
    }

    private static void markTemporal(ServerPlayer player) {
        player.getPersistentData().putLong(LAST_TEMPORAL, player.serverLevel().getGameTime());
    }

    private static UUID teamOf(ServerPlayer player) {
        if (FTBTeamsAPI.api().isManagerLoaded()) {
            return FTBTeamsAPI.api()
                    .getManager()
                    .getTeamForPlayer(player)
                    .map(team -> team.getId())
                    .orElse(player.getUUID());
        }
        return player.getUUID();
    }

    private static boolean hasAdvancement(MinecraftServer server, ServerPlayer player, ResourceLocation id) {
        var holder = server.getAdvancements().get(id);
        return holder != null
                && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static void award(MinecraftServer server, ServerPlayer player, ResourceLocation id, String criterion) {
        var holder = server.getAdvancements().get(id);
        if (holder != null) {
            player.getAdvancements().award(holder, criterion);
        }
    }

    private static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("temporalpatrol")
                .then(Commands.literal("off").executes(ctx -> toggle(ctx.getSource(), true)))
                .then(Commands.literal("on").executes(ctx -> toggle(ctx.getSource(), false)))
                .then(Commands.literal("start")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                    boolean started = start(ctx.getSource().getServer(), player, true);
                                    ctx.getSource()
                                            .sendSuccess(
                                                    () -> Component.translatable(
                                                            started
                                                                    ? "ftb.temporal_patrol.command.started"
                                                                    : "ftb.temporal_patrol.command.not_started",
                                                            player.getDisplayName()),
                                                    true);
                                    return started ? 1 : 0;
                                })))
                .then(Commands.literal("swarm")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
                                    boolean started =
                                            VariantSwarms.start(ctx.getSource().getServer(), player, true);
                                    ctx.getSource()
                                            .sendSuccess(
                                                    () -> Component.translatable(
                                                            started
                                                                    ? "ftb.temporal_patrol.command.swarm_started"
                                                                    : "ftb.temporal_patrol.command.not_started",
                                                            player.getDisplayName()),
                                                    true);
                                    return started ? 1 : 0;
                                })))
                .then(Commands.literal("stop")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            MinecraftServer server = ctx.getSource().getServer();
                            int count = PATROLS.size();
                            for (Iterator<Patrol> it = new ArrayList<>(PATROLS.values()).iterator(); it.hasNext(); ) {
                                end(server, it.next(), false);
                            }
                            ctx.getSource()
                                    .sendSuccess(
                                            () -> Component.translatable("ftb.temporal_patrol.command.stopped", count),
                                            true);
                            return count;
                        })));
    }

    private static int toggle(CommandSourceStack source, boolean optOut) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        player.getPersistentData().putBoolean(OPT_OUT, optOut);
        player.sendSystemMessage(
                Component.translatable(optOut ? "ftb.temporal_patrol.opted_out" : "ftb.temporal_patrol.opted_in")
                        .withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private static final class Patrol {
        final UUID id;
        final UUID target;
        final UUID team;
        final ResourceKey<Level> dimension;
        final String era;
        final Vec3 spot;
        final boolean peaceful;
        final List<EntityType<?>> pending = new ArrayList<>();
        final Set<UUID> alive = new HashSet<>();
        int spawned;
        int startTick;
        int nextArrival;
        UUID door;
        UUID seal;
        Vec3 lastDeath;

        Patrol(UUID id, UUID target, UUID team, ResourceKey<Level> dimension, String era, Vec3 spot, boolean peaceful) {
            this.id = id;
            this.target = target;
            this.team = team;
            this.dimension = dimension;
            this.era = era;
            this.spot = spot;
            this.peaceful = peaceful;
        }
    }
}
