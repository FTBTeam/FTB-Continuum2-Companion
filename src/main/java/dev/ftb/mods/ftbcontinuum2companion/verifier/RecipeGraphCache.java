package dev.ftb.mods.ftbcontinuum2companion.verifier;

import javax.annotation.Nullable;

import net.minecraft.server.MinecraftServer;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

public final class RecipeGraphCache {
    @Nullable
    private static volatile RecipeGraph cached;

    private RecipeGraphCache() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> {
            if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
                cached = null;
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> cached = null);
    }

    public static RecipeGraph get(MinecraftServer server) {
        RecipeGraph graph = cached;
        if (graph == null) {
            graph = RecipeGraph.build(server);
            cached = graph;
        }
        return graph;
    }
}
