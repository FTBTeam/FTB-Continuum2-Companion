package dev.ftb.mods.ftbcontinuum2companion.robot;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Robots {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CompanionRegistries.NAMESPACE);

    public static final Supplier<EntityType<RobotZombie>> ROBOT_ZOMBIE = ENTITY_TYPES.register(
            "robot_zombie",
            () -> EntityType.Builder.of(RobotZombie::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.74F)
                    .clientTrackingRange(8)
                    .build(CompanionRegistries.NAMESPACE + ":robot_zombie"));
    public static final Supplier<EntityType<RobotSkeleton>> ROBOT_SKELETON = ENTITY_TYPES.register(
            "robot_skeleton",
            () -> EntityType.Builder.of(RobotSkeleton::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .eyeHeight(1.74F)
                    .clientTrackingRange(8)
                    .build(CompanionRegistries.NAMESPACE + ":robot_skeleton"));

    public static final DeferredItem<DeferredSpawnEggItem> ROBOT_ZOMBIE_EGG = CompanionRegistries.ITEMS.register(
            "robot_zombie_spawn_egg",
            () -> new DeferredSpawnEggItem(ROBOT_ZOMBIE, 0x5C636E, 0xFF3B2B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ROBOT_SKELETON_EGG = CompanionRegistries.ITEMS.register(
            "robot_skeleton_spawn_egg",
            () -> new DeferredSpawnEggItem(ROBOT_SKELETON, 0xA0A8B2, 0xFF3B2B, new Item.Properties()));

    private static final ResourceKey<Level> LUNA =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("adv_rocketry", "luna"));
    private static final ResourceLocation LATE_MODERN =
            ResourceLocation.fromNamespaceAndPath("ftb", "lore/milestone/ev_hull");

    public static ModConfigSpec.DoubleValue NATURAL_SPAWN_CHANCE;
    public static ModConfigSpec.IntValue MAX_PER_PLAYER;

    private Robots() {}

    public static void define(ModConfigSpec.Builder b) {
        b.comment("Robot zombies and skeletons on other planets").push("robots");
        NATURAL_SPAWN_CHANCE = b.comment(
                        "Chance at each incursion roll that robots arrive near a late Modern player on the Moon")
                .defineInRange("natural_spawn_chance", 0.35, 0.0, 1.0);
        MAX_PER_PLAYER = b.defineInRange("max_per_player", 6, 0, 64);
        b.pop();
    }

    public static void init(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(Robots::createAttributes);
        modBus.addListener(Robots::buildCreativeTabs);
    }

    private static void createAttributes(EntityAttributeCreationEvent event) {
        event.put(ROBOT_ZOMBIE.get(), RobotZombie.createAttributes().build());
        event.put(ROBOT_SKELETON.get(), RobotSkeleton.createAttributes().build());
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ROBOT_ZOMBIE_EGG);
            event.accept(ROBOT_SKELETON_EGG);
        }
    }

    public static void naturalSpawn(
            ServerPlayer player, Predicate<ResourceLocation> hasAdvancement, Predicate<BlockPos> blocked) {
        if (player.level().dimension() != LUNA
                || !hasAdvancement.test(LATE_MODERN)
                || player.getRandom().nextDouble() >= NATURAL_SPAWN_CHANCE.get()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        int near = level.getEntitiesOfClass(
                        Mob.class,
                        player.getBoundingBox().inflate(64),
                        m -> m instanceof RobotZombie || m instanceof RobotSkeleton)
                .size();
        int count = Math.min(Mth.nextInt(player.getRandom(), 1, 2), MAX_PER_PLAYER.get() - near);
        for (int i = 0; i < count; i++) {
            spawnNear(
                    level,
                    player,
                    player.getRandom().nextBoolean() ? ROBOT_ZOMBIE.get() : ROBOT_SKELETON.get(),
                    blocked);
        }
    }

    private static void spawnNear(
            ServerLevel level, ServerPlayer player, EntityType<? extends Mob> type, Predicate<BlockPos> blocked) {
        RandomSource random = player.getRandom();
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 24 + random.nextDouble() * 16;
            int x = Mth.floor(player.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * dist);
            for (int dy = 6; dy >= -6; dy--) {
                BlockPos pos = BlockPos.containing(x, player.getY() + dy, z);
                if (!level.isLoaded(pos)
                        || !level.isEmptyBlock(pos)
                        || !level.isEmptyBlock(pos.above())
                        || !level.getBlockState(pos.below())
                                .isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                    continue;
                }
                if (blocked.test(pos)) {
                    break;
                }
                Mob mob = type.create(level);
                if (mob == null) {
                    return;
                }
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360F, 0F);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
                level.addFreshEntity(mob);
                return;
            }
        }
    }
}
