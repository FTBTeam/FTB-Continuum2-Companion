package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.fossilslegacy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import willatendo.fossilslegacy.server.entity.entities.ThrownJavelin;

// mod hasn't been updated in a while, this fix makes javelins retain their stack which means the correct javelin is
// picked up instead of a wooden one
// when chunk sare unloaded and reloaded
@Mixin(ThrownJavelin.class)
public abstract class ThrownJavelinPickupStackMixin {

    @Unique
    private static final String CONTINUUM2$STACK_TAG = "continuum2_javelin_stack";

    @Shadow
    private ItemStack itemStack;

    @Inject(method = "save(Lnet/minecraft/nbt/CompoundTag;)Z", at = @At("HEAD"))
    private void continuum2$saveJavelinStack(CompoundTag tag, CallbackInfoReturnable<Boolean> cir) {
        if (this.itemStack != null && !this.itemStack.isEmpty()) {
            Entity self = (Entity) (Object) this;
            tag.put(CONTINUUM2$STACK_TAG, this.itemStack.save(self.level().registryAccess()));
        }
    }

    @Inject(method = "load(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void continuum2$loadJavelinStack(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(CONTINUUM2$STACK_TAG, Tag.TAG_COMPOUND)) {
            Entity self = (Entity) (Object) this;
            ItemStack.parse(self.level().registryAccess(), tag.getCompound(CONTINUUM2$STACK_TAG))
                    .ifPresent(stack -> this.itemStack = stack);
        }
    }
}
