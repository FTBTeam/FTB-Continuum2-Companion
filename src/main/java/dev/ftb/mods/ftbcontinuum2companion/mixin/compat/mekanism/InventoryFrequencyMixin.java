package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.mekanism;

import com.google.common.collect.Table;

import java.util.HashSet;
import java.util.Set;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import dev.ftb.mods.ftbcontinuum2companion.compat.mekanism.EntangloporterEraLedger;
import dev.ftb.mods.ftbcontinuum2companion.compat.mekanism.EraSpanningFrequency;

import mekanism.common.lib.frequency.Frequency;
import mekanism.common.content.entangloporter.InventoryFrequency;
import mekanism.common.tile.TileEntityQuantumEntangloporter;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.neoforged.neoforge.server.ServerLifecycleHooks;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = InventoryFrequency.class, remap = false)
public abstract class InventoryFrequencyMixin implements EraSpanningFrequency {
    @Shadow
    @Final
    private Table<ResourceKey<Level>, BlockPos, TileEntityQuantumEntangloporter> activeQEs;

    @Override
    @Unique
    public boolean continuum2$spansEras() {
        if (!CompanionConfig.mekanismEraGate()) {
            return false;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return false;
        }
        Set<String> eras = new HashSet<>(EntangloporterEraLedger.get(server).erasFor((Frequency) (Object) this));
        for (ResourceKey<Level> dimension : this.activeQEs.rowKeySet()) {
            String era = EraChecks.eraOf(server, dimension);
            eras.add(era != null ? era : EraChecks.UNANCHORED);
            if (eras.size() > 1) {
                return true;
            }
        }
        return eras.size() > 1;
    }

    @Inject(method = "update", at = @At("HEAD"))
    private void continuum2$recordEra(BlockEntity blockEntity, CallbackInfoReturnable<Boolean> cir) {
        if (!CompanionConfig.mekanismEraGate() || !(blockEntity instanceof TileEntityQuantumEntangloporter)) {
            return;
        }
        Level level = blockEntity.getLevel();
        MinecraftServer server = level == null ? null : level.getServer();
        if (server == null) {
            return;
        }
        EntangloporterEraLedger.get(server).recordEra((Frequency) (Object) this, EraChecks.eraOrUnanchored(level));
    }

    @Inject(method = "handleEject", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraEject(long gameTime, CallbackInfo ci) {
        if (this.continuum2$spansEras()) {
            ci.cancel();
        }
    }
}
