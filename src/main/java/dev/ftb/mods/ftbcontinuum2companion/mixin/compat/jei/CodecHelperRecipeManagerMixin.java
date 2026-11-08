package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.jei;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "mezz.jei.library.helpers.CodecHelper", remap = false)
public abstract class CodecHelperRecipeManagerMixin {
    @WrapOperation(
            method = "*",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/item/crafting/RecipeManager;byKey(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"))
    private static Optional<RecipeHolder<?>> continuum2$currentRecipeManager(
            RecipeManager captured, ResourceLocation id, Operation<Optional<RecipeHolder<?>>> original) {
        ClientLevel level = Minecraft.getInstance().level;
        return original.call(level != null ? level.getRecipeManager() : captured, id);
    }
}
