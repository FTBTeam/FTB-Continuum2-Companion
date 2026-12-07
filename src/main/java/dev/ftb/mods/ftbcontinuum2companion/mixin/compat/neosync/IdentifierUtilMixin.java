package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.neosync;

import com.breakinblocks.neosync.common.utils.IdentifierUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = IdentifierUtil.class, remap = false)
public abstract class IdentifierUtilMixin {
    @Unique
    private static final String CONTINUUM2_TEAM_BASES = "ftbteambases";

    @Unique
    private static final String CONTINUUM2_PRIVATE_PREFIX = "private_for_";

    @Inject(method = "prettifyAsText", at = @At("HEAD"), cancellable = true)
    private static void continuum2$nameTeamBase(ResourceLocation identifier, CallbackInfoReturnable<Component> cir) {
        if (CONTINUUM2_TEAM_BASES.equals(identifier.getNamespace())
                && identifier.getPath().startsWith(CONTINUUM2_PRIVATE_PREFIX)) {
            cir.setReturnValue(Component.translatable("dimension.ftb.future_hub"));
        }
    }
}
