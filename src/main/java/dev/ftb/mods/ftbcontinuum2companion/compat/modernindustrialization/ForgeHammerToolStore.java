package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

public final class ForgeHammerToolStore extends SavedData {
    public static final String NAME = "continuum2_forge_hammer_tools";

    private static final SavedData.Factory<ForgeHammerToolStore> FACTORY =
            new SavedData.Factory<>(ForgeHammerToolStore::new, ForgeHammerToolStore::load, null);

    private final Map<BlockPos, ItemStack> tools = new HashMap<>();

    private ForgeHammerToolStore() {}

    public static ForgeHammerToolStore get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public ItemStack take(BlockPos pos) {
        ItemStack stack = tools.remove(pos.immutable());
        if (stack == null) {
            return ItemStack.EMPTY;
        }
        setDirty();
        return stack;
    }

    public boolean store(BlockPos pos, ItemStack stack) {
        if (stack.isEmpty() || tools.containsKey(pos)) {
            return false;
        }
        tools.put(pos.immutable(), stack.copy());
        setDirty();
        return true;
    }

    public void drop(ServerLevel level, BlockPos pos) {
        ItemStack stack = take(pos);
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        }
    }

    private static ForgeHammerToolStore load(CompoundTag tag, HolderLookup.Provider registries) {
        ForgeHammerToolStore store = new ForgeHammerToolStore();
        ListTag list = tag.getList("Tools", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (!stack.isEmpty()) {
                store.tools.put(BlockPos.of(entry.getLong("Pos")), stack);
            }
        }
        return store;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        tools.forEach((pos, stack) -> {
            CompoundTag entry = new CompoundTag();
            entry.putLong("Pos", pos.asLong());
            entry.put("Item", stack.save(registries));
            list.add(entry);
        });
        tag.put("Tools", list);
        return tag;
    }
}
