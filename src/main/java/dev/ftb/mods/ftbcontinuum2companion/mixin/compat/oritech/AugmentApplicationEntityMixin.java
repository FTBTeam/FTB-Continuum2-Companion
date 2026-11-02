package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentGuards;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentRules;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.Oritech;
import rearth.oritech.block.entity.augmenter.AugmentApplicationEntity;

@Mixin(value = AugmentApplicationEntity.class, remap = false)
public abstract class AugmentApplicationEntityMixin {
    private static final String RULES_KEY = "continuum2_augment_rules";

    @Shadow
    @Final
    public Set<ResourceLocation> researchedAugments;

    @Inject(method = "researchAugment", at = @At("HEAD"), cancellable = true)
    private void continuum2$guardResearch(ResourceLocation augment, boolean creative, Player player, CallbackInfo ci) {
        if (!AugmentGuards.canResearch((AugmentApplicationEntity) (Object) this, augment, creative, player)) {
            ci.cancel();
        }
    }

    @Inject(method = "installAugmentToPlayer", at = @At("HEAD"), cancellable = true)
    private void continuum2$guardInstall(ResourceLocation augment, Player player, CallbackInfo ci) {
        if (!AugmentGuards.canInstall((AugmentApplicationEntity) (Object) this, augment, player)) {
            ci.cancel();
        }
    }

    @Inject(method = "installAugmentToPlayer", at = @At("TAIL"))
    private void continuum2$afterInstall(ResourceLocation augment, Player player, CallbackInfo ci) {
        AugmentGuards.enforceEnabledExclusivity(augment, player);
    }

    @Inject(method = "removeAugmentFromPlayer", at = @At("HEAD"), cancellable = true)
    private void continuum2$guardRemove(ResourceLocation augment, Player player, CallbackInfo ci) {
        if (!AugmentGuards.canRemove(augment, player)) {
            ci.cancel();
        }
    }

    @Inject(method = "toggleAugmentForPlayer", at = @At("TAIL"))
    private static void continuum2$afterToggle(ResourceLocation augment, Player player, CallbackInfo ci) {
        AugmentGuards.enforceEnabledExclusivity(augment, player);
    }

    @Redirect(
            method = "saveAdditional",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/resources/ResourceLocation;getPath()Ljava/lang/String;"))
    private String continuum2$saveFullId(ResourceLocation id) {
        return id.toString();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void continuum2$markRules(CompoundTag nbt, HolderLookup.Provider lookup, CallbackInfo ci) {
        nbt.putInt(RULES_KEY, Math.max(nbt.getInt(RULES_KEY), AugmentRules.get().version()));
    }

    @Redirect(
            method = "loadAdditional",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lrearth/oritech/Oritech;id(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation continuum2$loadFullId(String stored) {
        return stored.indexOf(':') >= 0 ? ResourceLocation.parse(stored) : Oritech.id(stored);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void continuum2$dropRetired(CompoundTag nbt, HolderLookup.Provider lookup, CallbackInfo ci) {
        int version = AugmentRules.get().version();
        if (version > 0 && nbt.getInt(RULES_KEY) < version) {
            researchedAugments.removeAll(AugmentRules.get().retired());
        }
    }
}
