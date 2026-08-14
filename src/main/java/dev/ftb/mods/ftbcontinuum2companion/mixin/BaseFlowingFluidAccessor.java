package dev.ftb.mods.ftbcontinuum2companion.mixin;

import java.util.function.Supplier;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = BaseFlowingFluid.class, remap = false)
public interface BaseFlowingFluidAccessor {
    @Mutable
    @Accessor("bucket")
    void continuum2$setBucket(Supplier<Item> bucket);

    @Mutable
    @Accessor("block")
    void continuum2$setBlock(Supplier<LiquidBlock> block);
}
