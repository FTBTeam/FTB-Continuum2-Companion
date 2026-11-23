package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.EnergyApi;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import aztech.modern_industrialization.config.MIServerConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

public final class FeReceiverBridge {
    private static final List<ResourceLocation> BLOCKS = List.of(
            ResourceLocation.fromNamespaceAndPath("fluxnetworks", "flux_plug"),
            ResourceLocation.fromNamespaceAndPath("replication", "matter_network_pipe"));

    private FeReceiverBridge() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(EventPriority.HIGH, FeReceiverBridge::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        Block[] blocks = BLOCKS.stream()
                .flatMap(id -> BuiltInRegistries.BLOCK.getOptional(id).stream())
                .toArray(Block[]::new);
        if (blocks.length == 0) {
            return;
        }
        event.registerBlock(
                EnergyApi.SIDED,
                (level, pos, state, blockEntity, side) -> blockEntity == null ? null : new Receiver(level, pos, side),
                blocks);
    }

    private record Receiver(
            Level level, BlockPos pos, @Nullable Direction side) implements MIEnergyStorage.NoExtract {
        @Nullable
        private IEnergyStorage target() {
            return level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, side);
        }

        private static long ratio() {
            return Math.max(1, MIServerConfig.INSTANCE.forgeEnergyPerEu.getAsInt());
        }

        @Override
        public boolean canConnect(CableTier cableTier) {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }

        @Override
        public long receive(long maxReceive, boolean simulate) {
            IEnergyStorage target = target();
            if (target == null || maxReceive <= 0 || !target.canReceive()) {
                return 0;
            }
            long ratio = ratio();
            int offered = (int) (Math.min(maxReceive, Integer.MAX_VALUE / ratio) * ratio);
            int accepted = (int) (target.receiveEnergy(offered, true) / ratio * ratio);
            if (accepted <= 0) {
                return 0;
            }
            if (!simulate) {
                accepted = target.receiveEnergy(accepted, false);
            }
            return accepted / ratio;
        }

        @Override
        public long getAmount() {
            IEnergyStorage target = target();
            return target == null ? 0 : target.getEnergyStored() / ratio();
        }

        @Override
        public long getCapacity() {
            IEnergyStorage target = target();
            return target == null ? 0 : target.getMaxEnergyStored() / ratio();
        }
    }
}
