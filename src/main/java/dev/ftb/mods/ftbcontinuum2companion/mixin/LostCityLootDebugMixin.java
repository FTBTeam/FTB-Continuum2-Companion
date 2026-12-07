package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import mcjty.lostcities.worldgen.lost.cityassets.IBuildingPart;
import mcjty.lostcities.worldgen.lost.cityassets.Palette;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "mcjty.lostcities.worldgen.LostCityTerrainFeature", remap = false)
public abstract class LostCityLootDebugMixin {
    @Inject(method = "handleLoot", at = @At("HEAD"))
    private void continuum2$logHandleLoot(
            BuildingInfo info,
            IBuildingPart part,
            WorldGenLevel world,
            BlockState state,
            Palette.Info inf,
            CallbackInfo ci) {
        if (!CompanionConfig.debugLostCitiesLoot()) {
            return;
        }
        WorldgenRescue.LOGGER.info(
                "[loot-debug] handleLoot part {} loot {} noLoot {} info {} chunk {}",
                part.getName(),
                inf.loot(),
                info.noLoot,
                System.identityHashCode(info),
                info.coord.chunkX() + "," + info.coord.chunkZ());
    }

    @Inject(method = "createLoot", at = @At("TAIL"))
    private static void continuum2$logLoot(
            BuildingInfo info,
            RandomSource random,
            LevelAccessor world,
            BlockPos pos,
            BuildingInfo.ConditionTodo todo,
            IDimensionInfo diminfo,
            CallbackInfo ci) {
        if (!CompanionConfig.debugLostCitiesLoot()) {
            return;
        }
        BlockEntity be = world.getBlockEntity(pos);
        Object table = be instanceof RandomizableContainerBlockEntity container ? container.getLootTable() : null;
        WorldgenRescue.LOGGER.info(
                "[loot-debug] createLoot {} chunk status {} block entity {} table {}",
                pos,
                world.getChunk(pos).getPersistedStatus(),
                be == null ? "none" : be.getClass().getSimpleName(),
                table);
    }
}
