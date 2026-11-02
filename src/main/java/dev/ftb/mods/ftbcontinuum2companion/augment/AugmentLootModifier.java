package dev.ftb.mods.ftbcontinuum2companion.augment;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public final class AugmentLootModifier extends LootModifier {
    public static final MapCodec<AugmentLootModifier> CODEC =
            RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, AugmentLootModifier::new));

    public static final TagKey<Item> EXCLUDED =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ftb", "augment_bonus_loot_excluded"));

    private static final double TREASURE_CAP = 0.25;
    private static final double ARCHAEOLOGY_CAP = 0.5;

    public AugmentLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)) {
            return loot;
        }
        ResourceLocation table = context.getQueriedLootTableId();
        String path = table.getPath();
        if (path.startsWith("chests/") || path.contains("/chests/")) {
            treasure(loot, context, player);
        } else if (path.startsWith("archaeology/") || path.contains("/archaeology/")) {
            archaeology(loot, context, player, table);
        }
        return loot;
    }

    private static boolean ordinary(ItemStack stack) {
        return !stack.isEmpty()
                && !stack.is(EXCLUDED)
                && !stack.isEnchanted()
                && stack.getRarity() != Rarity.RARE
                && stack.getRarity() != Rarity.EPIC;
    }

    private static void treasure(ObjectArrayList<ItemStack> loot, LootContext context, ServerPlayer player) {
        double chance = Math.min(TREASURE_CAP, AugmentAttributes.value(player, AugmentAttributes.TREASURE_CHANCE));
        if (chance <= 0 || context.getRandom().nextDouble() >= chance) {
            return;
        }
        List<ItemStack> eligible =
                loot.stream().filter(AugmentLootModifier::ordinary).toList();
        if (eligible.isEmpty()) {
            return;
        }
        ItemStack pick = eligible.get(context.getRandom().nextInt(eligible.size()));
        loot.add(pick.copyWithCount(Math.max(1, Math.min(pick.getCount(), pick.getMaxStackSize()))));
    }

    private static void archaeology(
            ObjectArrayList<ItemStack> loot, LootContext context, ServerPlayer player, ResourceLocation id) {
        double chance = Math.min(ARCHAEOLOGY_CAP, AugmentAttributes.value(player, AugmentAttributes.ARCHAEOLOGY_BONUS));
        if (chance <= 0 || context.getRandom().nextDouble() >= chance) {
            return;
        }
        MinecraftServer server = context.getLevel().getServer();
        LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
        table.getRandomItemsRaw(context, stack -> {
            if (ordinary(stack)) {
                loot.add(stack);
            }
        });
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
