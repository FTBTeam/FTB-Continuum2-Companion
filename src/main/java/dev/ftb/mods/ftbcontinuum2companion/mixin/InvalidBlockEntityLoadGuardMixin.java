package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockEntity.class)
public abstract class InvalidBlockEntityLoadGuardMixin {
    @WrapMethod(method = "loadStatic")
    private static BlockEntity continuum2$skipInvalidBlockEntity(
            BlockPos pos,
            BlockState state,
            CompoundTag tag,
            HolderLookup.Provider registries,
            Operation<BlockEntity> original) {
        try {
            return original.call(pos, state, tag, registries);
        } catch (Throwable t) {
            if (t instanceof VirtualMachineError vmError) {
                throw vmError;
            }
            if (!CompanionConfig.tolerateInvalidBlockEntities()) {
                throw t;
            }
            WorldgenRescue.LOGGER.warn(
                    "Dropping invalid block entity at {} (block {}) on load: {}", pos, state, t.toString());
            return null;
        }
    }
}
