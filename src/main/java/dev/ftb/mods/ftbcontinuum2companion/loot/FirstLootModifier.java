package dev.ftb.mods.ftbcontinuum2companion.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import org.jetbrains.annotations.NotNull;

public final class FirstLootModifier extends LootModifier {
    public static final MapCodec<FirstLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance)
            .and(Codec.STRING.fieldOf("stage").forGetter(m -> m.stage))
            .and(ItemStack.CODEC.listOf().fieldOf("items").forGetter(m -> m.items))
            .apply(instance, FirstLootModifier::new));

    private final String stage;
    private final List<ItemStack> items;

    public FirstLootModifier(LootItemCondition[] conditions, String stage, List<ItemStack> items) {
        super(conditions);
        this.stage = stage;
        this.items = items;
    }

    @Override
    protected @NotNull ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player)) {
            return loot;
        }
        if (player.getTags().contains(stage) || !player.addTag(stage)) {
            return loot;
        }
        for (ItemStack stack : items) {
            loot.add(stack.copy());
        }
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
