package dev.ftb.mods.ftbcontinuum2companion.drone.machine;

import aztech.modern_industrialization.api.energy.CableTier;
import aztech.modern_industrialization.api.machine.component.CrafterAccess;
import aztech.modern_industrialization.api.machine.component.EnergyAccess;
import aztech.modern_industrialization.api.machine.component.ItemAccess;
import aztech.modern_industrialization.api.machine.holder.CrafterComponentHolder;
import aztech.modern_industrialization.api.machine.holder.EnergyComponentHolder;
import aztech.modern_industrialization.api.machine.holder.EnergyListComponentHolder;
import aztech.modern_industrialization.inventory.ConfigurableItemStack;
import aztech.modern_industrialization.machines.blockentities.ElectricCraftingMachineBlockEntity;
import aztech.modern_industrialization.machines.components.EnergyComponent;
import aztech.modern_industrialization.util.Simulation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.fml.ModList;

public final class DroneMachines {
    private DroneMachines() {}

    public static boolean isMachine(BlockEntity be) {
        return be instanceof CrafterComponentHolder && !energy(be).isEmpty();
    }

    public static long euPerTick(BlockEntity be) {
        if (!(be instanceof CrafterComponentHolder holder)) {
            return 0;
        }
        CrafterAccess crafter = holder.getCrafterComponent();
        return crafter.hasActiveRecipe() ? crafter.getCurrentRecipeEu() : 0;
    }

    public static long maxInput(BlockEntity be) {
        if (be instanceof ElectricCraftingMachineBlockEntity machine) {
            return machine.getCableTier().getMaxTransfer();
        }
        long total = 0;
        for (EnergyComponent component : energy(be)) {
            total += Math.min(component.getCapacity(), Math.max(1, euPerTick(be)));
        }
        return Math.max(total, euPerTick(be));
    }

    public static List<EnergyComponent> energy(BlockEntity be) {
        List<EnergyComponent> out = new ArrayList<>();
        if (be instanceof EnergyComponentHolder holder && holder.getEnergyComponent() instanceof EnergyComponent c) {
            out.add(c);
        }
        if (be instanceof EnergyListComponentHolder holder) {
            for (EnergyAccess access : holder.getEnergyComponents()) {
                if (access instanceof EnergyComponent c) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    public static long drain(BlockEntity be, long amount) {
        long left = amount;
        for (EnergyComponent component : energy(be)) {
            if (left <= 0) {
                break;
            }
            left -= component.consumeEu(left, Simulation.ACT);
        }
        if (amount != left) {
            be.setChanged();
        }
        return amount - left;
    }

    public static long insert(BlockEntity be, long amount, CableTier tier) {
        long left = amount;
        boolean tiers = ModList.get().isLoaded("mi_energy_tiers");
        for (EnergyComponent component : energy(be)) {
            if (left <= 0) {
                break;
            }
            left -= tiers ? TierBridge.supply(be, component, left, tier) : component.insertEu(left, Simulation.ACT);
        }
        if (amount != left) {
            be.setChanged();
        }
        return amount - left;
    }

    public static CableTier tier(BlockEntity be) {
        return be instanceof ElectricCraftingMachineBlockEntity machine ? machine.getCableTier() : null;
    }

    public static CableTier oneAbove(CableTier installed) {
        if (installed.compareTo(CableTier.LV) <= 0) {
            return CableTier.MV;
        }
        if (installed.compareTo(CableTier.MV) <= 0) {
            return CableTier.HV;
        }
        return null;
    }

    public static void initTierBridge() {
        if (ModList.get().isLoaded("mi_energy_tiers")) {
            TierBridge.init();
        }
    }

    public static List<ConfigurableItemStack> outputs(BlockEntity be) {
        List<ConfigurableItemStack> out = new ArrayList<>();
        if (be instanceof CrafterComponentHolder holder) {
            for (ItemAccess access : holder.getCrafterComponent().getInventory().getItemOutputs()) {
                if (access instanceof ConfigurableItemStack stack) {
                    out.add(stack);
                }
            }
        }
        return out;
    }

    public static BlockEntity loudest(
            ServerLevel level, BlockPos center, int range, java.util.function.Predicate<BlockEntity> allowed) {
        BlockEntity best = null;
        long bestEu = 0;
        double bestDist = Double.MAX_VALUE;
        int r2 = range * range;
        for (int cx = (center.getX() - range) >> 4; cx <= (center.getX() + range) >> 4; cx++) {
            for (int cz = (center.getZ() - range) >> 4; cz <= (center.getZ() + range) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be.isRemoved()
                            || be.getBlockPos().distSqr(center) > r2
                            || !isMachine(be)
                            || !allowed.test(be)) {
                        continue;
                    }
                    long eu = euPerTick(be);
                    if (eu <= 0) {
                        continue;
                    }
                    double dist = be.getBlockPos().distSqr(center);
                    if (eu > bestEu || (eu == bestEu && dist < bestDist)) {
                        best = be;
                        bestEu = eu;
                        bestDist = dist;
                    }
                }
            }
        }
        return best;
    }
}
