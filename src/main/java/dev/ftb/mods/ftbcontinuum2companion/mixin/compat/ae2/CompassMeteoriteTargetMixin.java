package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ae2;

import appeng.core.definitions.AEBlocks;
import appeng.server.services.compass.ServerCompassService;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

// spawnPressesInMeteorites = false also removes the Mysterious Cube, the only block the compass indexes
@Mixin(value = ServerCompassService.class, remap = false)
public abstract class CompassMeteoriteTargetMixin {
    @Unique
    private static final ResourceLocation CONTINUUM2$METEORITE =
            ResourceLocation.fromNamespaceAndPath("ae2", "meteorite");

    @WrapOperation(
            method =
                    "updateArea(Lappeng/server/services/compass/CompassRegion;Lnet/minecraft/world/level/chunk/ChunkAccess;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/chunk/PalettedContainer;count(Lnet/minecraft/world/level/chunk/PalettedContainer$CountConsumer;)V"))
    private static void continuum2$meteoriteChunksOnly(
            PalettedContainer<BlockState> states,
            PalettedContainer.CountConsumer<BlockState> counter,
            Operation<Void> original,
            @Local(argsOnly = true) ChunkAccess chunk) {
        if (continuum2$inMeteorite(chunk)) {
            original.call(states, counter);
        }
    }

    @ModifyExpressionValue(
            method =
                    "updateArea(Lappeng/server/services/compass/CompassRegion;Lnet/minecraft/world/level/chunk/ChunkAccess;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lappeng/block/misc/MysteriousCubeBlock;defaultBlockState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState continuum2$certusTarget(BlockState cube) {
        return AEBlocks.QUARTZ_BLOCK.block().defaultBlockState();
    }

    @Unique
    private static boolean continuum2$inMeteorite(ChunkAccess chunk) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return false;
        }
        Structure meteorite =
                server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(CONTINUUM2$METEORITE);
        return meteorite != null && !chunk.getReferencesForStructure(meteorite).isEmpty();
    }
}
