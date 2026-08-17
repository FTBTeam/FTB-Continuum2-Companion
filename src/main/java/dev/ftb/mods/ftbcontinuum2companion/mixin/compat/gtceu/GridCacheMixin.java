package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.gtceu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ListTag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.integration.map.cache.GridCache", remap = false)
public abstract class GridCacheMixin {
    private static final Logger CONTINUUM2$LOGGER = LoggerFactory.getLogger("Continuum2/OreVeinCache");

    @WrapMethod(method = "fromNBT", require = 0)
    private void continuum2$dropStaleVeins(ListTag tag, HolderLookup.Provider registries, Operation<Void> original) {
        try {
            original.call(tag, registries);
        } catch (RuntimeException e) {
            CONTINUUM2$LOGGER.warn("Discarding {} cached ore vein entries that no longer resolve: {}",
                tag.size(), e.getMessage());
        }
    }
}
