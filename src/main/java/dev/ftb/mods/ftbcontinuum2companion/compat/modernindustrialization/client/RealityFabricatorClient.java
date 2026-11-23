package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.client;

import aztech.modern_industrialization.machines.multiblocks.MultiblockMachineBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ContinuumMultiblocks;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class RealityFabricatorClient {
    private RealityFabricatorClient() {}

    @SuppressWarnings("unchecked")
    public static void register() {
        BlockEntityType<?> type = BuiltInRegistries.BLOCK_ENTITY_TYPE.get(ContinuumMultiblocks.EFAB_MK4_ID);
        if (type != null) {
            BlockEntityRenderers.register(
                    (BlockEntityType<MultiblockMachineBlockEntity>) type, RealityFabricatorRenderer::new);
        }
    }
}
