package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.mozaik;

import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

@Pseudo
@Mixin(targets = "com.mod.mozaik.polyomino.ShardStack", remap = false)
public abstract class ShardStackMixin {
    @Shadow
    @Final
    private ResourceKey<?> material;

    @Shadow
    private int count;

    @Override
    public int hashCode() {
        return 31 * material.location().hashCode() + count;
    }
}
