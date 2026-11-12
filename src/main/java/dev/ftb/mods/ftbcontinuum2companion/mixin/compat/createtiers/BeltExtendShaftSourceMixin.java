package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.createtiers;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.compat.createtiers.BeltShaftSources;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.belt.BeltSlicer", remap = false)
public abstract class BeltExtendShaftSourceMixin {
    @Unique
    private static final ThreadLocal<BeltShaftSources.Source> continuum2$clicked = new ThreadLocal<>();

    @Unique
    private static final ThreadLocal<BeltShaftSources.Source> continuum2$merged = new ThreadLocal<>();

    @Inject(method = "useConnector", at = @At("HEAD"))
    private static void continuum2$captureClickedEnd(
            CallbackInfoReturnable<?> cir, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        continuum2$merged.remove();
        BeltShaftSources.Source source = BeltShaftSources.capture(level, pos);
        if (source == null) {
            continuum2$clicked.remove();
        } else {
            continuum2$clicked.set(source);
        }
    }

    @WrapOperation(
            method = "useConnector",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;switchToBlockState(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
                            ordinal = 0))
    private static void continuum2$clearClickedEnd(
            Level level, BlockPos pos, BlockState state, Operation<Void> original) {
        original.call(level, pos, state);
        if (continuum2$clicked.get() != null) {
            BeltShaftSources.clear(level, pos);
        }
    }

    @WrapOperation(
            method = "useConnector",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z",
                            ordinal = 1))
    private static boolean continuum2$moveSourceToNewEnd(
            Level level, BlockPos next, BlockState state, int flags, Operation<Boolean> original) {
        boolean placed = original.call(level, next, state, flags);
        BeltShaftSources.Source source = continuum2$clicked.get();
        if (source != null) {
            BeltShaftSources.restore(level, next, source);
        }
        return placed;
    }

    @WrapOperation(
            method = "useConnector",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;switchToBlockState(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
                            ordinal = 1))
    private static void continuum2$captureMergedEnd(
            Level level, BlockPos next, BlockState state, Operation<Void> original) {
        BeltShaftSources.Source source = BeltShaftSources.capture(level, next);
        original.call(level, next, state);
        if (source != null) {
            continuum2$merged.set(source);
            BeltShaftSources.clear(level, next);
        }
    }

    @WrapOperation(
            method = "useConnector",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/player/Inventory;placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;)V",
                            ordinal = 0))
    private static void continuum2$refundMergedSources(Inventory inventory, ItemStack stack, Operation<Void> original) {
        BeltShaftSources.Source clicked = continuum2$clicked.get();
        BeltShaftSources.Source merged = continuum2$merged.get();
        if (clicked == null
                || merged == null
                || clicked.refund().isEmpty()
                || merged.refund().isEmpty()) {
            original.call(inventory, stack);
            return;
        }
        original.call(inventory, clicked.refund().copy());
        original.call(inventory, merged.refund().copy());
    }

    @Inject(method = "useConnector", at = @At("RETURN"))
    private static void continuum2$clearCaptures(CallbackInfoReturnable<?> cir) {
        continuum2$clicked.remove();
        continuum2$merged.remove();
    }
}
