package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.MIText;
import aztech.modern_industrialization.datagen.datamap.MIDataMapProvider;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MIDataMapProvider.class, remap = false)
public abstract class ItemTooltipDataMapMixin {
    @WrapWithCondition(
            method = "gatherItemTooltips",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Laztech/modern_industrialization/datagen/datamap/MIDataMapProvider;addItemTooltip(Ljava/lang/String;Laztech/modern_industrialization/MIText;)V"))
    private boolean continuum2$onlyRegisteredItems(MIDataMapProvider provider, String path, MIText text) {
        return BuiltInRegistries.ITEM.containsKey(
                ResourceLocation.fromNamespaceAndPath("modern_industrialization", path));
    }
}
