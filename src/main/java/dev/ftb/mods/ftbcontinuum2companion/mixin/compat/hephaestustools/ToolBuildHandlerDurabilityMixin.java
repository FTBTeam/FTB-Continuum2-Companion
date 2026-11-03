package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestustools;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.titammods.hephaestus_tools.tools.helper.ToolBuildHandler", remap = false)
public abstract class ToolBuildHandlerDurabilityMixin {
    @Unique
    private static final TagKey<Item> CONTINUUM2$DURABILITY_BONUS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("ftb", "hephaestus_durability_bonus"));

    @Unique
    private static final double CONTINUUM2$MULTIPLIER = 1.5;

    @ModifyArg(
            method = "calculateProperties",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/titammods/hephaestus_tools/tools/nbt/ToolPropertiesData$Builder;durability(I)Lcom/titammods/hephaestus_tools/tools/nbt/ToolPropertiesData$Builder;"),
            require = 1)
    private static int continuum2$pickaxeDurability(int durability, @Local(argsOnly = true) ItemStack stack) {
        if (stack.is(CONTINUUM2$DURABILITY_BONUS)) {
            return (int) Math.round(durability * CONTINUUM2$MULTIPLIER);
        }
        return durability;
    }
}
