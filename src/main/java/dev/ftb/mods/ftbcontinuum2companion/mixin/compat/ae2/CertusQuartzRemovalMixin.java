package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.block.AEBaseBlock;
import appeng.core.definitions.AEBlocks;
import appeng.decorative.AEDecorativeBlock;
import appeng.server.services.compass.ServerCompassService;
import dev.ftb.mods.ftbcontinuum2companion.compat.ae2.MeteoriteCompass;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = AEDecorativeBlock.class, remap = false)
public abstract class CertusQuartzRemovalMixin extends AEBaseBlock {
    protected CertusQuartzRemovalMixin(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (level instanceof ServerLevel serverLevel
                && state.is(AEBlocks.QUARTZ_BLOCK.block())
                && MeteoriteCompass.isInMeteorite(serverLevel.getChunk(pos))) {
            ServerCompassService.notifyBlockChange(serverLevel, pos);
        }
    }
}
