package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.miei;

import aztech.modern_industrialization.machines.MachineBlockEntity;
import com.breakinblocks.miei.chronon.tempad.ChrononBuffer;
import com.breakinblocks.miei.chronon.tempad.ChrononHatchBlockEntity;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ChrononHatchBlockEntity.class, remap = false)
public abstract class ChrononHatchSyncMixin {
    @Unique
    private static final int continuum2$SYNC_INTERVAL = 10;

    @Shadow
    @Final
    private ChrononBuffer buffer;

    @Unique
    private int continuum2$syncedChronons = -1;

    @Unique
    private long continuum2$nextChrononSync;

    @Inject(method = "tick", at = @At("TAIL"))
    private void continuum2$syncChronons(CallbackInfo ci) {
        MachineBlockEntity self = (MachineBlockEntity) (Object) this;
        if (!(self.getLevel() instanceof ServerLevel level)) {
            return;
        }
        int stored = buffer.stored();
        if (stored == continuum2$syncedChronons) {
            return;
        }
        long now = level.getGameTime();
        if (now < continuum2$nextChrononSync) {
            return;
        }
        continuum2$syncedChronons = stored;
        continuum2$nextChrononSync = now + continuum2$SYNC_INTERVAL;
        self.sync(false);
    }
}
