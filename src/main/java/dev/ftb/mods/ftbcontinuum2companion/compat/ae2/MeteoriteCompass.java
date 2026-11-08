package dev.ftb.mods.ftbcontinuum2companion.compat.ae2;

import appeng.server.services.compass.ServerCompassService;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public final class MeteoriteCompass {
    private static final ResourceLocation METEORITE = ResourceLocation.fromNamespaceAndPath("ae2", "meteorite");

    private MeteoriteCompass() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(MeteoriteCompass::onChunkLoad);
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk()
                && event.getLevel() instanceof ServerLevel level
                && event.getChunk() instanceof LevelChunk chunk) {
            ServerCompassService.updateArea(level, chunk);
        }
    }

    public static boolean isInMeteorite(ChunkAccess chunk) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return false;
        }
        Structure meteorite =
                server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(METEORITE);
        return meteorite != null && !chunk.getReferencesForStructure(meteorite).isEmpty();
    }
}
