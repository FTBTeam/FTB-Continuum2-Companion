package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.gtceu;

import com.gregtechceu.gtceu.client.util.AssetEventListener;
import com.gregtechceu.gtceu.client.util.ModelEventHelper;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.UnbakedModel;
import net.neoforged.bus.api.Event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ModelEventHelper.class, remap = false)
public abstract class ModelEventHelperMixin {
    private static final Logger CONTINUUM2$LOGGER = LoggerFactory.getLogger("Continuum2/GTAssetPass");

    private static final Set<String> CONTINUUM2$REPORTED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    @WrapOperation(
        method = "onModifyBakingResult",
        at = @At(
            value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/client/util/AssetEventListener$BakedModelReplacement;"
                + "modifyBakedModel(Lnet/minecraft/client/resources/model/ModelResourceLocation;"
                + "Lnet/minecraft/client/resources/model/BakedModel;"
                + "Lnet/minecraft/client/resources/model/UnbakedModel;"
                + "Lnet/minecraft/client/resources/model/ModelBakery;)"
                + "Lnet/minecraft/client/resources/model/BakedModel;"),
        require = 1)
    private static BakedModel continuum2$guardModelReplacement(
        AssetEventListener.BakedModelReplacement replacement,
        ModelResourceLocation modelLocation,
        BakedModel model,
        UnbakedModel rootModel,
        ModelBakery modelBakery,
        Operation<BakedModel> original) {
        if (!CompanionConfig.tolerateGtceuModelPassErrors()) {
            return original.call(replacement, modelLocation, model, rootModel, modelBakery);
        }
        try {
            return original.call(replacement, modelLocation, model, rootModel, modelBakery);
        } catch (Throwable failure) {
            continuum2$report(String.valueOf(modelLocation), model, failure);
            return model;
        }
    }

    @WrapOperation(
        method = { "onAtlasStitched", "onRegisterAdditional" },
        at = @At(
            value = "INVOKE",
            target = "Lcom/gregtechceu/gtceu/client/util/AssetEventListener;"
                + "accept(Lnet/neoforged/bus/api/Event;)V"),
        require = 2)
    private static void continuum2$guardAssetListener(
        AssetEventListener<Event> listener,
        Event event,
        Operation<Void> original) {
        if (!CompanionConfig.tolerateGtceuModelPassErrors()) {
            original.call(listener, event);
            return;
        }
        try {
            original.call(listener, event);
        } catch (Throwable failure) {
            continuum2$report(listener.getClass().getName(), null, failure);
        }
    }

    @Unique
    private static void continuum2$report(String subject, BakedModel model, Throwable failure) {
        if (!CONTINUUM2$REPORTED.add(subject)) {
            return;
        }
        CONTINUUM2$LOGGER.warn(
            "GregTech asset pass failed on {} (model class {}). Skipping it so mod loading can continue; "
                + "that model gets no GregTech connected-texture handling.",
            subject, model == null ? "n/a" : model.getClass().getName(), failure);
    }
}
