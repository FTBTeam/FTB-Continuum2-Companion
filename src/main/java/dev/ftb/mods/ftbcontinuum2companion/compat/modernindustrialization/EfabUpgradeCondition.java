package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.machines.MachineBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import aztech.modern_industrialization.machines.recipe.MachineRecipe;
import aztech.modern_industrialization.machines.recipe.condition.MachineProcessCondition;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public record EfabUpgradeCondition(ResourceLocation block) implements MachineProcessCondition {
    public static final MapCodec<EfabUpgradeCondition> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(ResourceLocation.CODEC.fieldOf("block").forGetter(EfabUpgradeCondition::block))
                    .apply(instance, EfabUpgradeCondition::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EfabUpgradeCondition> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, EfabUpgradeCondition::block, EfabUpgradeCondition::new);

    @Override
    public boolean canProcessRecipe(Context context, MachineRecipe recipe) {
        MachineBlockEntity blockEntity = context.getBlockEntity();
        if (!(blockEntity instanceof MultiblockMachineBlockEntity machine) || !machine.isShapeValid()) {
            return false;
        }
        if (ContinuumMultiblocks.EFAB_MK4_ID.equals(
                BuiltInRegistries.BLOCK.getKey(machine.getBlockState().getBlock()))) {
            return true;
        }
        Level level = context.getLevel();
        ShapeTemplate shape = machine.getActiveShape();
        Direction facing = machine.getOrientation().facingDirection;
        for (Map.Entry<BlockPos, SimpleMember> member : shape.simpleMembers.entrySet()) {
            if (member.getValue() instanceof UpgradeSlotMember) {
                BlockPos pos = ShapeMatcher.toWorldPos(machine.getBlockPos(), facing, member.getKey());
                if (block.equals(
                        BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()))) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void appendDescription(List<Component> list) {
        list.add(Component.translatable(
                "continuum2.condition.efab_upgrade",
                BuiltInRegistries.BLOCK.get(block).getName()));
    }

    @Override
    public ItemStack icon() {
        return new ItemStack(BuiltInRegistries.BLOCK.get(block));
    }

    @Override
    public MapCodec<? extends MachineProcessCondition> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, ? extends MachineProcessCondition> streamCodec() {
        return STREAM_CODEC;
    }
}
