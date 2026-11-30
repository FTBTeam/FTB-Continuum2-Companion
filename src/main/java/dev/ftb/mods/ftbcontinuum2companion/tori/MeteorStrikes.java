package dev.ftb.mods.ftbcontinuum2companion.tori;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class MeteorStrikes extends SavedData {
    private static final String NAME = "continuum2_meteor_strikes";
    private static final long KEEP_RESOLVED = 20L * 60 * 60 * 24;
    static final TicketController TICKETS = new TicketController(
            ResourceLocation.fromNamespaceAndPath("continuum2", "meteor_strike"),
            (level, helper) -> helper.getEntityTickets().keySet().forEach(helper::removeAllTickets));

    public enum State {
        PENDING,
        DONE,
        BLOCKED,
        CANCELLED
    }

    private static final class Strike {
        final UUID id;
        final ResourceLocation recipe;
        final MeteorTarget target;
        final UUID operator;
        final int radius;
        State state = State.PENDING;
        boolean spawned;
        long spawnedAt;
        long resolvedAt;
        boolean ticketed;

        Strike(UUID id, ResourceLocation recipe, MeteorTarget target, UUID operator, int radius) {
            this.id = id;
            this.recipe = recipe;
            this.target = target;
            this.operator = operator;
            this.radius = radius;
        }
    }

    private final Map<UUID, Strike> strikes = new LinkedHashMap<>();

    public static MeteorStrikes get(MinecraftServer server) {
        return server.overworld()
                .getDataStorage()
                .computeIfAbsent(new Factory<>(MeteorStrikes::new, MeteorStrikes::load), NAME);
    }

    static void registerTickets(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
    }

    public UUID launch(ResourceLocation recipe, MeteorTarget target, UUID operator, int radius) {
        UUID id = UUID.randomUUID();
        strikes.put(id, new Strike(id, recipe, target, operator, radius));
        setDirty();
        return id;
    }

    @Nullable
    public State take(UUID id) {
        Strike strike = strikes.get(id);
        if (strike == null) {
            return null;
        }
        if (strike.state != State.PENDING) {
            strikes.remove(id);
            setDirty();
        }
        return strike.state;
    }

    void resolve(MinecraftServer server, UUID id, State state) {
        Strike strike = strikes.get(id);
        if (strike == null || strike.state != State.PENDING) {
            return;
        }
        strike.state = state;
        strike.resolvedAt = server.overworld().getGameTime();
        release(server, strike);
        setDirty();
    }

    void land(ServerLevel level, UUID id, BlockPos pos, RecipeHolder<MeteorRecipe> recipe) {
        Strike strike = strikes.get(id);
        if (strike == null || strike.state != State.PENDING) {
            return;
        }
        MinecraftServer server = level.getServer();
        if (MeteorClaims.blockedBy(level, pos, reach(recipe.value()), strike.operator)
                .isPresent()) {
            resolve(server, id, State.BLOCKED);
            return;
        }
        MeteorEntity.impact(level, pos, recipe, id);
        resolve(server, id, State.DONE);
    }

    static int reach(MeteorRecipe recipe) {
        return recipe.radius() + Math.max(2, Mth.ceil(recipe.explosionPower() * 2.4F));
    }

    Optional<UUID> operator(UUID id) {
        return Optional.ofNullable(strikes.get(id)).map(strike -> strike.operator);
    }

    static void tick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.overworld().getGameTime() % 5 != 0) {
            return;
        }
        get(server).tickStrikes(server);
    }

    private void tickStrikes(MinecraftServer server) {
        long now = server.overworld().getGameTime();
        Iterator<Strike> iterator = strikes.values().iterator();
        while (iterator.hasNext()) {
            Strike strike = iterator.next();
            if (strike.state != State.PENDING) {
                if (now - strike.resolvedAt > KEEP_RESOLVED) {
                    iterator.remove();
                    setDirty();
                }
                continue;
            }
            ServerLevel level = server.getLevel(strike.target.dimension());
            Optional<RecipeHolder<MeteorRecipe>> recipe = Tori.meteor(server.getRecipeManager(), strike.recipe);
            if (level == null || recipe.isEmpty()) {
                strike.state = State.CANCELLED;
                strike.resolvedAt = now;
                setDirty();
                continue;
            }
            Optional<Component> blocked = MeteorClaims.blockedBy(
                    level, strike.target.pos(), reach(recipe.get().value()), strike.operator);
            if (blocked.isPresent()) {
                strike.state = State.BLOCKED;
                strike.resolvedAt = now;
                release(server, strike);
                setDirty();
                continue;
            }
            if (!strike.ticketed) {
                forEachChunk(strike, chunk -> TICKETS.forceChunk(level, strike.id, chunk.x, chunk.z, true, true));
                strike.ticketed = true;
                setDirty();
            }
            if (!strike.spawned) {
                if (!level.hasChunk(
                        strike.target.pos().getX() >> 4, strike.target.pos().getZ() >> 4)) {
                    continue;
                }
                spawn(level, strike, recipe.get());
                strike.spawned = true;
                strike.spawnedAt = now;
                setDirty();
                continue;
            }
            if (now - strike.spawnedAt > CompanionConfig.toriFlightTimeoutTicks()) {
                land(level, strike.id, strike.target.pos(), recipe.get());
            }
        }
    }

    private static void spawn(ServerLevel level, Strike strike, RecipeHolder<MeteorRecipe> recipe) {
        BlockPos target = strike.target.pos();
        double height = CompanionConfig.toriSpawnHeight();
        Vec3 aim = Vec3.atCenterOf(target);
        Vec3 start = aim.add(height * 0.35, height, height * 0.15);
        double ticks = Math.max(1.0, Math.ceil(aim.distanceTo(start) / MeteorEntity.SPEED));
        Vec3 velocity =
                aim.subtract(start).scale(1.0 / ticks).add(0.0, MeteorEntity.GRAVITY * (ticks - 1.0) / 2.0, 0.0);
        MeteorEntity meteor = new MeteorEntity(Tori.METEOR_ENTITY.get(), level);
        meteor.setup(strike.id, recipe, start, velocity);
        level.addFreshEntity(meteor);
    }

    private void release(MinecraftServer server, Strike strike) {
        if (!strike.ticketed) {
            return;
        }
        ServerLevel level = server.getLevel(strike.target.dimension());
        if (level != null) {
            forEachChunk(strike, chunk -> TICKETS.forceChunk(level, strike.id, chunk.x, chunk.z, false, true));
        }
        strike.ticketed = false;
    }

    private static void forEachChunk(Strike strike, java.util.function.Consumer<ChunkPos> action) {
        BlockPos pos = strike.target.pos();
        int reach = strike.radius + (int) (CompanionConfig.toriSpawnHeight() * 0.35) + 2;
        ChunkPos min = new ChunkPos(pos.offset(-reach, 0, -reach));
        ChunkPos max = new ChunkPos(pos.offset(reach, 0, reach));
        for (int x = min.x; x <= max.x; x++) {
            for (int z = min.z; z <= max.z; z++) {
                action.accept(new ChunkPos(x, z));
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Strike strike : strikes.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", strike.id);
            entry.putString("Recipe", strike.recipe.toString());
            MeteorTarget.CODEC
                    .encodeStart(NbtOps.INSTANCE, strike.target)
                    .result()
                    .ifPresent(nbt -> entry.put("Target", nbt));
            entry.putUUID("Operator", strike.operator);
            entry.putInt("Radius", strike.radius);
            entry.putString("State", strike.state.name());
            entry.putBoolean("Spawned", strike.spawned);
            entry.putLong("SpawnedAt", strike.spawnedAt);
            entry.putLong("ResolvedAt", strike.resolvedAt);
            list.add(entry);
        }
        tag.put("Strikes", list);
        return tag;
    }

    private static MeteorStrikes load(CompoundTag tag, HolderLookup.Provider registries) {
        MeteorStrikes data = new MeteorStrikes();
        for (Tag raw : tag.getList("Strikes", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) raw;
            ResourceLocation recipe = ResourceLocation.tryParse(entry.getString("Recipe"));
            Optional<MeteorTarget> target = MeteorTarget.CODEC
                    .parse(NbtOps.INSTANCE, entry.get("Target"))
                    .result();
            if (recipe == null || target.isEmpty()) {
                continue;
            }
            Strike strike = new Strike(
                    entry.getUUID("Id"), recipe, target.get(), entry.getUUID("Operator"), entry.getInt("Radius"));
            try {
                strike.state = State.valueOf(entry.getString("State"));
            } catch (IllegalArgumentException e) {
                strike.state = State.CANCELLED;
            }
            strike.spawned = entry.getBoolean("Spawned");
            strike.spawnedAt = entry.getLong("SpawnedAt");
            strike.resolvedAt = entry.getLong("ResolvedAt");
            data.strikes.put(strike.id, strike);
        }
        return data;
    }
}
