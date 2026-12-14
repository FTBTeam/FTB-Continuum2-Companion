package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.mbtool;

import dev.ftb.mods.ftbcontinuum2companion.compat.mbtool.MbtoolControllerOrientation;
import igentuman.mbtool.util.BlockReplacementPreferences;
import igentuman.mbtool.util.MultiblockBuilder;
import igentuman.mbtool.util.MultiblockStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultiblockBuilder.class, remap = false)
public abstract class MultiblockBuilderOrientationMixin {
    @Inject(method = "placeBlockAsPlayer", at = @At("RETURN"), require = 0)
    private static void continuum2$trackController(
            Level level, Player player, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && ModList.get().isLoaded("modern_industrialization")) {
            MbtoolControllerOrientation.track(level, pos);
        }
    }

    @Inject(
            method =
                    "buildMultiblock(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ligentuman/mbtool/util/MultiblockStructure;Lnet/minecraft/core/BlockPos;ILigentuman/mbtool/util/BlockReplacementPreferences;)Ligentuman/mbtool/util/MultiblockBuilder$BuildResult;",
            at = @At("RETURN"),
            require = 0)
    private static void continuum2$orientControllers(
            Level level,
            Player player,
            ItemStack tool,
            MultiblockStructure structure,
            BlockPos pos,
            int rotation,
            BlockReplacementPreferences preferences,
            CallbackInfoReturnable<?> cir) {
        if (ModList.get().isLoaded("modern_industrialization")) {
            MbtoolControllerOrientation.flush(level);
        }
    }
}
