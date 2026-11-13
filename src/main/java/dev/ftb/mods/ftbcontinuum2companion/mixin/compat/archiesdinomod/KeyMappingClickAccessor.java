package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.archiesdinomod;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingClickAccessor {
    @Accessor("clickCount")
    int continuum2$getClickCount();

    @Accessor("clickCount")
    void continuum2$setClickCount(int count);
}
