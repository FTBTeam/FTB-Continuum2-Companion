package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerAdvancementManager.class)
public abstract class ServerAdvancementManagerDisplayMixin {
    @Unique
    private static final String CONTINUUM2$SHOWN_NAMESPACE = "ftb";

    @Unique
    private static final int CONTINUUM2$MAX_DEPTH = 64;

    @Inject(
            method =
                    "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"))
    private void continuum2$hideForeignAdvancements(
            Map<ResourceLocation, JsonElement> advancements,
            ResourceManager resourceManager,
            ProfilerFiller profiler,
            CallbackInfo ci) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : advancements.entrySet()) {
            if (entry.getValue() instanceof JsonObject json
                    && json.has("display")
                    && !continuum2$inShownTree(advancements, entry.getKey())) {
                json.remove("display");
            }
        }
    }

    @Unique
    private static boolean continuum2$inShownTree(
            Map<ResourceLocation, JsonElement> advancements, ResourceLocation id) {
        ResourceLocation current = id;
        for (int depth = 0; current != null && depth < CONTINUUM2$MAX_DEPTH; depth++) {
            if (CONTINUUM2$SHOWN_NAMESPACE.equals(current.getNamespace())) {
                return true;
            }
            JsonElement element = advancements.get(current);
            if (!(element instanceof JsonObject json) || !json.has("parent")) {
                return false;
            }
            current = ResourceLocation.tryParse(json.get("parent").getAsString());
        }
        return false;
    }
}
