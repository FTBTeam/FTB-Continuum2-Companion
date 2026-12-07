package dev.ftb.mods.ftbcontinuum2companion.drone;

import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

public final class DroneClaims {
    private DroneClaims() {}

    private static ClaimedChunk claim(ServerLevel level, BlockPos pos) {
        if (!ModList.get().isLoaded("ftbchunks") || !FTBChunksAPI.api().isManagerLoaded()) {
            return null;
        }
        return FTBChunksAPI.api()
                .getManager()
                .getChunk(new ChunkDimPos(level.dimension(), pos.getX() >> 4, pos.getZ() >> 4));
    }

    public static boolean claimed(ServerLevel level, BlockPos pos) {
        return claim(level, pos) != null;
    }

    public static boolean pausedForOfflineTeam(ServerLevel level, BlockPos pos) {
        ClaimedChunk chunk = claim(level, pos);
        return chunk != null && chunk.getTeamData().getTeam().getOnlineMembers().isEmpty();
    }
}
