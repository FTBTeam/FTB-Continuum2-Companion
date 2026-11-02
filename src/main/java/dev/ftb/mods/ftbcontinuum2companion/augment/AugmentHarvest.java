package dev.ftb.mods.ftbcontinuum2companion.augment;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class AugmentHarvest {
    public static final TagKey<Block> CROPS =
            TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("ftb", "augment_crops"));
    public static final TagKey<Item> CROP_BONUS_EXCLUDED =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ftb", "augment_crop_bonus_excluded"));

    private static final int FORTUNE_CAP = 3;
    private static final int GROWTH_INTERVAL = 40;
    private static final double GROWTH_RANGE = 8.0;

    private static final Map<UUID, Double> XP_REMAINDER = new ConcurrentHashMap<>();

    private AugmentHarvest() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(BlockDropsEvent.class, AugmentHarvest::onDrops);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, AugmentHarvest::onTick);
        NeoForge.EVENT_BUS.addListener(PlayerXpEvent.XpChange.class, AugmentHarvest::onXp);
    }

    private static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)
                || event.getDrops().isEmpty()) {
            return;
        }
        ServerLevel level = event.getLevel();
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        harvestMode(event, player, level, state, pos);
        if (state.is(CROPS) && isMature(state)) {
            greenThumb(event, player, level, pos);
            precisionHarvest(event, player, level, state, pos);
        }
    }

    private static void harvestMode(
            BlockDropsEvent event, ServerPlayer player, ServerLevel level, BlockState state, BlockPos pos) {
        ItemStack tool = event.getTool();
        if (tool.isEmpty() || (state.requiresCorrectToolForDrops() && !player.hasCorrectToolForDrops(state))) {
            return;
        }
        Holder<Enchantment> fortune = enchantment(level, Enchantments.FORTUNE);
        Holder<Enchantment> silk = enchantment(level, Enchantments.SILK_TOUCH);
        if (EnchantmentHelper.getItemEnchantmentLevel(fortune, tool) > 0
                || EnchantmentHelper.getItemEnchantmentLevel(silk, tool) > 0) {
            return;
        }
        ItemStack virtual = tool.copy();
        boolean silkMode = Augments.isTypeEnabled(player, ContinuumAugment.Type.SILK_TOUCH_MODE);
        if (silkMode) {
            virtual.enchant(silk, 1);
        } else if (Augments.isTypeEnabled(player, ContinuumAugment.Type.FORTUNE_MODE)) {
            int bonus = (int) AugmentAttributes.value(player, AugmentAttributes.FORTUNE_BONUS);
            virtual.enchant(fortune, Math.min(FORTUNE_CAP, 1 + bonus));
        } else {
            return;
        }
        List<ItemStack> drops = Block.getDrops(state, level, pos, event.getBlockEntity(), player, virtual);
        ItemEntity template = event.getDrops().getFirst();
        event.getDrops().clear();
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                event.getDrops().add(new ItemEntity(level, template.getX(), template.getY(), template.getZ(), drop));
            }
        }
        if (silkMode) {
            event.setDroppedExperience(0);
        }
    }

    private static Holder<Enchantment> enchantment(ServerLevel level, ResourceKey<Enchantment> key) {
        return level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
    }

    private static BlockState youngest(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                int min = age.getPossibleValues().stream()
                        .mapToInt(Integer::intValue)
                        .min()
                        .orElse(0);
                return state.setValue(age, min);
            }
        }
        return null;
    }

    public static boolean isMature(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                int max = age.getPossibleValues().stream()
                        .mapToInt(Integer::intValue)
                        .max()
                        .orElse(0);
                return state.getValue(age) >= max;
            }
        }
        return false;
    }

    private static void greenThumb(BlockDropsEvent event, ServerPlayer player, ServerLevel level, BlockPos pos) {
        double chance = Math.min(0.5, AugmentAttributes.value(player, AugmentAttributes.CROP_BONUS));
        if (chance <= 0 || player.getRandom().nextDouble() >= chance) {
            return;
        }
        for (ItemEntity entity : event.getDrops()) {
            ItemStack stack = entity.getItem();
            if (!stack.isEmpty() && !stack.is(Tags.Items.SEEDS) && !stack.is(CROP_BONUS_EXCLUDED)) {
                event.getDrops()
                        .add(new ItemEntity(
                                level, entity.getX(), entity.getY(), entity.getZ(), stack.copyWithCount(1)));
                return;
            }
        }
    }

    private static void precisionHarvest(
            BlockDropsEvent event, ServerPlayer player, ServerLevel level, BlockState state, BlockPos pos) {
        if (!Augments.isTypeEnabled(player, ContinuumAugment.Type.PRECISION_HARVEST) || !level.isEmptyBlock(pos)) {
            return;
        }
        BlockState replant = youngest(state);
        if (replant == null || !replant.canSurvive(level, pos)) {
            return;
        }
        ItemStack seed = state.getBlock().getCloneItemStack(level, pos, state);
        if (seed.isEmpty()) {
            return;
        }
        List<ItemEntity> drops = new ArrayList<>(event.getDrops());
        for (ItemEntity entity : drops) {
            ItemStack stack = entity.getItem();
            if (ItemStack.isSameItem(stack, seed)) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    event.getDrops().remove(entity);
                }
                level.setBlockAndUpdate(pos, replant);
                return;
            }
        }
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % GROWTH_INTERVAL != 0) {
            return;
        }
        double bonus = Math.min(1.0, AugmentAttributes.value(player, AugmentAttributes.BABY_GROWTH));
        if (bonus <= 0) {
            return;
        }
        int ticks = (int) Math.round(GROWTH_INTERVAL * bonus);
        for (Animal mob : player.level()
                .getEntitiesOfClass(
                        Animal.class,
                        player.getBoundingBox().inflate(GROWTH_RANGE),
                        mob -> mob.isAlive() && mob.getAge() < 0)) {
            mob.setAge(Math.min(0, mob.getAge() + ticks));
        }
    }

    private static void onXp(PlayerXpEvent.XpChange event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) {
            return;
        }
        double bonus = Math.min(0.25, AugmentAttributes.value(player, AugmentAttributes.XP_BONUS));
        if (bonus <= 0) {
            return;
        }
        double total = XP_REMAINDER.getOrDefault(player.getUUID(), 0.0) + event.getAmount() * bonus;
        int whole = (int) Math.floor(total);
        XP_REMAINDER.put(player.getUUID(), total - whole);
        if (whole > 0) {
            event.setAmount(event.getAmount() + whole);
        }
    }
}
