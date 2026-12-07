package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.api.screen.widgets.LabelWidget;
import rearth.oritech.api.screen.widgets.ScrollWidget;
import rearth.oritech.client.ui.PlayerModifierScreen;

@Mixin(value = PlayerModifierScreen.class, remap = false)
public abstract class PlayerModifierScreenMixin {
    private static final String[] BRANCHES = {"combat", "survival", "exploration", "production"};
    private static final int[] BRANCH_START_UI_X = {4, 64, 114, 164};
    private static final int[] BRANCH_COLUMNS = {6, 5, 5, 5};
    private static final int COLUMN_PITCH_UI_X = 10;

    @ModifyArg(
            method = "buildAugmentCanvas",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lrearth/oritech/api/screen/widgets/ScrollWidget;withVerticalScroll(Z)Lrearth/oritech/api/screen/widgets/ScrollWidget;"))
    private boolean continuum2$verticalScroll(boolean vertical) {
        return true;
    }

    @Inject(method = "buildAugmentCanvas", at = @At("TAIL"))
    private void continuum2$branchLabels(
            int mainX, int mainY, int mainWidth, int mainHeight, CallbackInfo ci, @Local ScrollWidget augmentCanvas) {
        for (int i = 0; i < BRANCHES.length; i++) {
            int left = 20 + BRANCH_START_UI_X[i] * 4 - 16;
            int width = (BRANCH_COLUMNS[i] - 1) * COLUMN_PITCH_UI_X * 4 + 32;
            LabelWidget label = new LabelWidget(
                    left,
                    4,
                    width,
                    10,
                    Component.translatable("continuum2.augment.branch." + BRANCHES[i])
                            .withStyle(ChatFormatting.BOLD));
            label.withAlignment(LabelWidget.Alignment.CENTER);
            augmentCanvas.addChild(label);
        }
    }
}
