package dev.ftb.mods.ftbcontinuum2companion.tori;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

public final class MeteorClaims {
    private static final boolean FTB_CHUNKS = ModList.get().isLoaded("ftbchunks");

    private MeteorClaims() {}

    public static Optional<Component> blockedBy(ServerLevel level, BlockPos center, int radius, UUID owner) {
        if (!FTB_CHUNKS) {
            return Optional.empty();
        }
        return FtbChunksClaims.blockedBy(level, center, radius, owner);
    }
}
