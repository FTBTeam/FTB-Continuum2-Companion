package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.compat.create.ContraptionLoad;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KineticBlockEntity.class, remap = false)
public abstract class KineticBlockEntityCarriedStressMixin implements ContraptionLoad.Holder {
    @Unique
    private static final String CONTINUUM2_IMPACT_KEY = "Continuum2CarriedImpact";

    @Unique
    private static final String CONTINUUM2_TOOLS_KEY = "Continuum2CarriedTools";

    @Shadow
    protected float lastStressApplied;

    @Unique
    private float continuum2$carriedImpact;

    @Unique
    private int continuum2$carriedTools;

    @Unique
    private ContraptionLoad.Load continuum2$gantryLoad = ContraptionLoad.Load.NONE;

    @Unique
    private long continuum2$gantrySeen = Long.MIN_VALUE;

    @ModifyReturnValue(method = "calculateStressApplied", at = @At("RETURN"))
    private float continuum2$addCarriedStress(float impact) {
        if (continuum2$carriedImpact <= 0F) {
            return impact;
        }
        float total = impact + continuum2$carriedImpact;
        lastStressApplied = total;
        return total;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void continuum2$refreshCarriedStress(CallbackInfo ci) {
        KineticBlockEntity self = (KineticBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level != null && !level.isClientSide) {
            ContraptionLoad.refresh(self);
        }
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void continuum2$writeCarriedStress(
            CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if (clientPacket && continuum2$carriedTools > 0) {
            compound.putFloat(CONTINUUM2_IMPACT_KEY, continuum2$carriedImpact);
            compound.putInt(CONTINUUM2_TOOLS_KEY, continuum2$carriedTools);
        }
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void continuum2$readCarriedStress(
            CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if (clientPacket) {
            continuum2$carriedImpact = compound.getFloat(CONTINUUM2_IMPACT_KEY);
            continuum2$carriedTools = compound.getInt(CONTINUUM2_TOOLS_KEY);
        }
    }

    @Override
    public float continuum2$carriedImpact() {
        return continuum2$carriedImpact;
    }

    @Override
    public int continuum2$carriedTools() {
        return continuum2$carriedTools;
    }

    @Override
    public void continuum2$setCarried(float impact, int tools) {
        continuum2$carriedImpact = impact;
        continuum2$carriedTools = tools;
    }

    @Override
    public ContraptionLoad.Load continuum2$gantryLoad(long gameTime, boolean overStressed) {
        if (continuum2$gantryLoad.tools() == 0) {
            return ContraptionLoad.Load.NONE;
        }
        if (!ContraptionLoad.gantryLoadFresh(continuum2$gantrySeen, gameTime, overStressed)) {
            continuum2$gantryLoad = ContraptionLoad.Load.NONE;
        }
        return continuum2$gantryLoad;
    }

    @Override
    public void continuum2$reportGantry(ContraptionLoad.Load load, long gameTime) {
        continuum2$gantryLoad = continuum2$gantrySeen == gameTime ? continuum2$gantryLoad.plus(load) : load;
        continuum2$gantrySeen = gameTime;
    }

    @Override
    public void continuum2$releaseGantry() {
        continuum2$gantryLoad = ContraptionLoad.Load.NONE;
        continuum2$gantrySeen = Long.MIN_VALUE;
    }
}
