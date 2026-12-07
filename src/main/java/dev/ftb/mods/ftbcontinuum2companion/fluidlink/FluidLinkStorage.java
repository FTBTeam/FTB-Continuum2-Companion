package dev.ftb.mods.ftbcontinuum2companion.fluidlink;

import dev.ftb.mods.ftbcontinuum2companion.compat.CrossEraFluids;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public final class FluidLinkStorage extends SavedData {
    public static final String NAME = "continuum2_fluid_links";
    public static final int CAPACITY = 64_000;

    private static final SavedData.Factory<FluidLinkStorage> FACTORY =
            new SavedData.Factory<>(FluidLinkStorage::new, FluidLinkStorage::load, null);

    private final Map<String, FluidTank> tanks = new HashMap<>();

    private FluidLinkStorage() {}

    public static FluidLinkStorage get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public FluidTank tank(UUID owner, DyeColor channel) {
        return tanks.computeIfAbsent(key(owner, channel), key -> newTank());
    }

    private static String key(UUID owner, DyeColor channel) {
        return owner + "/" + channel.getSerializedName();
    }

    private FluidTank newTank() {
        return new FluidTank(CAPACITY, CrossEraFluids::allowed) {
            @Override
            protected void onContentsChanged() {
                setDirty();
            }
        };
    }

    private static FluidLinkStorage load(CompoundTag tag, HolderLookup.Provider registries) {
        FluidLinkStorage storage = new FluidLinkStorage();
        ListTag list = tag.getList("Tanks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            FluidTank tank = storage.newTank();
            tank.setFluid(FluidStack.parseOptional(registries, entry.getCompound("Fluid")));
            storage.tanks.put(entry.getString("Key"), tank);
        }
        return storage;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        tanks.forEach((key, tank) -> {
            if (tank.isEmpty()) {
                return;
            }
            CompoundTag entry = new CompoundTag();
            entry.putString("Key", key);
            entry.put("Fluid", tank.getFluid().saveOptional(registries));
            list.add(entry);
        });
        tag.put("Tanks", list);
        return tag;
    }
}
