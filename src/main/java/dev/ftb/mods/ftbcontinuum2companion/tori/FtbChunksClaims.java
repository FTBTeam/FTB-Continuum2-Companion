package dev.ftb.mods.ftbcontinuum2companion.tori;

import dev.ftb.mods.ftbchunks.api.ChunkTeamData;
import dev.ftb.mods.ftbchunks.api.ClaimedChunk;
import dev.ftb.mods.ftbchunks.api.FTBChunksAPI;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

final class FtbChunksClaims {
    private FtbChunksClaims() {}

    static Optional<Component> blockedBy(ServerLevel level, BlockPos center, int radius, UUID owner) {
        if (!FTBChunksAPI.api().isManagerLoaded()) {
            return Optional.empty();
        }
        ChunkPos min = new ChunkPos(center.offset(-radius, 0, -radius));
        ChunkPos max = new ChunkPos(center.offset(radius, 0, radius));
        for (int x = min.x; x <= max.x; x++) {
            for (int z = min.z; z <= max.z; z++) {
                ClaimedChunk chunk = FTBChunksAPI.api().getManager().getChunk(new ChunkDimPos(level.dimension(), x, z));
                if (chunk == null) {
                    continue;
                }
                ChunkTeamData team = chunk.getTeamData();
                if (team.isTeamMember(owner) || team.isAlly(owner)) {
                    continue;
                }
                return Optional.of(Component.translatable(
                        "continuum2.tori.claimed", team.getTeam().getName()));
            }
        }
        return Optional.empty();
    }
}
