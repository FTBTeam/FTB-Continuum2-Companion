package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nautec;

import com.breakinblocks.nautec.content.resonantstorage.CisternStore;
import dev.ftb.mods.ftbcontinuum2companion.compat.nautec.CrossEraFluidStore;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = CisternStore.class, remap = false)
public abstract class CisternStoreMixin implements CrossEraFluidStore {
    @Unique
    private boolean continuum2$crossEra;

    @Override
    public boolean continuum2$crossEra() {
        return continuum2$crossEra;
    }

    @Override
    public void continuum2$setCrossEra(boolean crossEra) {
        continuum2$crossEra = crossEra;
    }
}
