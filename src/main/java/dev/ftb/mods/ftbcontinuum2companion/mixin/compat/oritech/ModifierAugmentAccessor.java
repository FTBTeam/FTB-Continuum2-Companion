package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import rearth.oritech.block.entity.augmenter.api.ModifierAugment;

@Mixin(value = ModifierAugment.class, remap = false)
public interface ModifierAugmentAccessor {
    @Accessor("targetAttribute")
    Holder<Attribute> continuum2$targetAttribute();
}
