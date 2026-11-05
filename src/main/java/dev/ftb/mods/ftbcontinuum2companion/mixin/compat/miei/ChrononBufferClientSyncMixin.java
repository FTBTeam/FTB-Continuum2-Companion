package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.miei;

import com.breakinblocks.miei.chronon.tempad.ChrononBuffer;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ChrononBuffer.class, remap = false)
public abstract class ChrononBufferClientSyncMixin {
    @Shadow
    private int stored;

    @Shadow
    @Final
    private int capacity;

    public void writeClientNbt(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("chronons", stored);
    }

    public void readClientNbt(CompoundTag tag, HolderLookup.Provider registries) {
        stored = Math.max(0, Math.min(capacity, tag.getInt("chronons")));
    }
}
