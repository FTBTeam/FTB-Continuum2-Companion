package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.dwm;

import dev.ftb.mods.ftbcontinuum2companion.endgame.EdgeOfTime;
import java.util.List;
import net.drgmes.dwm.common.tardis.TardisStateManager;
import net.drgmes.dwm.common.tardis.systems.TardisBaseSystem;
import net.drgmes.dwm.common.tardis.systems.TardisSystemResearch;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TardisSystemResearch.class, remap = false)
public abstract class TardisSystemResearchMixin extends TardisBaseSystem {
    private TardisSystemResearchMixin(TardisStateManager tardis) {
        super(tardis);
    }

    @Inject(method = "getValidDimensions", at = @At("RETURN"), require = 1)
    private void continuum2$hideEdgeOfTime(CallbackInfoReturnable<List<ResourceKey<Level>>> cir) {
        ServerLevel interior = this.tardis.getWorld();
        if (interior == null || !EdgeOfTime.isAttuned(interior.getServer(), interior.dimension())) {
            cir.getReturnValue().remove(EdgeOfTime.LEVEL);
        }
    }
}
