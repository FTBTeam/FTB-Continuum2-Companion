package dev.ftb.mods.ftbcontinuum2companion.tori;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.energy.CableTierHolder;
import aztech.modern_industrialization.api.energy.EnergyApi;
import aztech.modern_industrialization.api.energy.MIEnergyStorage;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

final class ToriEnergy {
    private ToriEnergy() {}

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(EnergyApi.SIDED, Tori.BLOCK_ENTITY.get(), (tori, side) -> new Input(tori));
    }

    static CableTier maxTier() {
        CableTier tier = CableTier.getTier(CompanionConfig.toriEnergyTier());
        return tier == null ? CableTier.EV : tier;
    }

    static CableTier tierFor(long eu) {
        return CableTier.allTiers().stream()
                .sorted(Comparator.comparingLong(CableTier::getEu))
                .filter(tier -> tier.getEu() >= eu)
                .findFirst()
                .orElseGet(() -> CableTier.allTiers().stream()
                        .max(Comparator.comparingLong(CableTier::getEu))
                        .orElseThrow());
    }

    static boolean accepts(long eu) {
        return tierFor(eu).getEu() <= maxTier().getEu();
    }

    static Component tierName(long eu) {
        return tierFor(eu).shortEnglishName();
    }

    private record Input(ToriBlockEntity tori) implements MIEnergyStorage.NoExtract, CableTierHolder {
        @Override
        public boolean canConnect(CableTier tier) {
            return tier.getEu() <= maxTier().getEu();
        }

        @Override
        public CableTier getCableTier() {
            return maxTier();
        }

        @Override
        public long receive(long maxReceive, boolean simulate) {
            return tori.receiveEu(Math.min(maxReceive, maxTier().getMaxTransfer()), simulate);
        }

        @Override
        public long getAmount() {
            return tori.euStored();
        }

        @Override
        public long getCapacity() {
            return tori.euCapacity();
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
