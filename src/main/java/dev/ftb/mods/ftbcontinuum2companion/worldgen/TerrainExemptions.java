package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.mixin.SinglePoolElementAccessor;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;

public final class TerrainExemptions {
    private TerrainExemptions() {}

    public static boolean exempt(PoolElementStructurePiece piece) {
        if (!((Object) piece.getElement() instanceof SinglePoolElementAccessor single)) {
            return false;
        }
        Optional<ResourceLocation> template = single.continuum2$template().left();
        if (template.isEmpty()) {
            return false;
        }
        String id = template.get().toString();
        for (String entry : CompanionConfig.terrainAdaptationExemptTemplates()) {
            if (entry.endsWith("/") ? id.startsWith(entry) : id.equals(entry)) {
                return true;
            }
        }
        return false;
    }
}
