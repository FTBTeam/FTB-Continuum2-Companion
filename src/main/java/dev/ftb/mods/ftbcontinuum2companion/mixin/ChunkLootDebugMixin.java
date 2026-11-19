package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ProtoChunk.class, LevelChunk.class})
public abstract class ChunkLootDebugMixin {
    @Inject(method = "removeBlockEntity", at = @At("HEAD"))
    private void continuum2$logLootRemoval(BlockPos pos, CallbackInfo ci) {
        if (!CompanionConfig.debugLostCitiesLoot()) {
            return;
        }
        ChunkAccess chunk = (ChunkAccess) (Object) this;
        BlockEntity be = chunk.getBlockEntity(pos);
        CompoundTag pending = chunk.getBlockEntityNbt(pos);
        boolean tabled = be instanceof RandomizableContainerBlockEntity container && container.getLootTable() != null
                || pending != null && pending.contains("LootTable");
        if (tabled) {
            WorldgenRescue.LOGGER.warn(
                    "[loot-debug] removeBlockEntity {} on {} status {} state {}",
                    pos,
                    chunk.getClass().getSimpleName(),
                    chunk.getPersistedStatus(),
                    chunk.getBlockState(pos),
                    new Throwable("trace"));
        }
    }

    @Inject(method = "setBlockEntity", at = @At("HEAD"))
    private void continuum2$logLootReplace(BlockEntity incoming, CallbackInfo ci) {
        if (!CompanionConfig.debugLostCitiesLoot()) {
            return;
        }
        ChunkAccess chunk = (ChunkAccess) (Object) this;
        BlockEntity old = chunk.getBlockEntity(incoming.getBlockPos());
        if (old != null
                && old != incoming
                && old instanceof RandomizableContainerBlockEntity container
                && container.getLootTable() != null
                && !(incoming instanceof RandomizableContainerBlockEntity next && next.getLootTable() != null)) {
            WorldgenRescue.LOGGER.warn(
                    "[loot-debug] setBlockEntity replaced a looted {} at {} on {} status {}",
                    old.getClass().getSimpleName(),
                    incoming.getBlockPos(),
                    chunk.getClass().getSimpleName(),
                    chunk.getPersistedStatus(),
                    new Throwable("trace"));
        }
    }
}
