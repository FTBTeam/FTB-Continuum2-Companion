package dev.ftb.mods.ftbcontinuum2companion.compat.nuclearcraft;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ProcessorEnergyGate {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProcessorEnergyGate.class);

    private static boolean resolved;
    private static boolean broken;
    private static Field beField;
    private static Method hasEnergyStorage;
    private static Method generatesRecipeEnergy;
    private static Field energyStorageField;
    private static Method getEnergyStored;
    private static Class<?> processorRecipeClass;
    private static Method getEnergyPerTick;

    private ProcessorEnergyGate() {}

    public static boolean canStart(Object recipeInfo, Object recipe) {
        if (!resolve(recipeInfo)) {
            return true;
        }
        try {
            if (!processorRecipeClass.isInstance(recipe)) {
                return true;
            }
            long needed = ((Number) getEnergyPerTick.invoke(recipe)).longValue();
            if (needed <= 0) {
                return true;
            }
            Object be = beField.get(recipeInfo);
            if (be == null || !(boolean) hasEnergyStorage.invoke(be) || (boolean) generatesRecipeEnergy.invoke(be)) {
                return true;
            }
            Object storage = energyStorageField.get(be);
            if (storage == null) {
                return true;
            }
            return ((Number) getEnergyStored.invoke(storage)).longValue() >= needed;
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
            return true;
        }
    }

    private static synchronized boolean resolve(Object recipeInfo) {
        if (resolved) {
            return !broken;
        }
        resolved = true;
        try {
            ClassLoader loader = recipeInfo.getClass().getClassLoader();
            beField = recipeInfo.getClass().getField("be");
            Class<?> beClass = Class.forName("igentuman.nc.block_entity.GlobalBlockEntity", false, loader);
            hasEnergyStorage = beClass.getMethod("hasEnergyStorage");
            generatesRecipeEnergy = beClass.getMethod("generatesRecipeEnergy");
            energyStorageField = beClass.getField("energyStorage");
            getEnergyStored = energyStorageField.getType().getMethod("getEnergyStoredL");
            processorRecipeClass = Class.forName("igentuman.nc.recipe.UniversalProcessorRecipe", false, loader);
            getEnergyPerTick = processorRecipeClass.getMethod("getEnergyPerTick");
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
        }
        return !broken;
    }

    private static void fail(Exception e) {
        if (!broken) {
            broken = true;
            LOGGER.error(
                    "[nuclearcraft] the processor energy gate could not read NuclearCraft; recipes start unpowered again",
                    e);
        }
    }
}
