package dev.ftb.mods.ftbcontinuum2companion.mixin.client;

import dev.ftb.mods.ftbcontinuum2companion.compat.mbtool.MiMultiblockStructures;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Multi Builder Tool labels structures with the lang key {@code mbtool.structure.<name>}. MI shapes are only known
 * at runtime (KubeJS adds some), so their names are answered here instead of from a lang file.
 */
@Mixin(value = ClientLanguage.class, remap = false)
public abstract class ClientLanguageStructureNameMixin {
    @Inject(method = "getOrDefault", at = @At("HEAD"), cancellable = true, require = 0)
    private void continuum2$miStructureName(String key, String fallback, CallbackInfoReturnable<String> cir) {
        if (key.startsWith("mbtool.structure.mi_")) {
            String name = MiMultiblockStructures.displayName(key);
            if (name != null) {
                cir.setReturnValue(name);
            }
        }
    }
}
