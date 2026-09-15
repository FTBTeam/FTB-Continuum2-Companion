package dev.ftb.mods.ftbcontinuum2companion.compat.immersiveengineering;

import blusunrize.immersiveengineering.common.blocks.multiblocks.IETemplateMultiblock;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * Mirrors {@code blusunrize.immersiveengineering.common.blocks.multiblocks.ShelfMultiblock}: a
 * 4x4x2 structure whose master sits at the origin and whose hammer trigger is the (1,1,1) cell.
 */
public class CastIronShelfMultiblock extends IETemplateMultiblock {
    public CastIronShelfMultiblock() {
        super(
            ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "multiblocks/cast_iron_shelf"),
            new BlockPos(0, 0, 0),
            new BlockPos(1, 1, 1),
            new BlockPos(4, 4, 2),
            CastIronShelf.REGISTRATION
        );
    }

    @Override
    public float getManualScale() {
        return 13;
    }
}
