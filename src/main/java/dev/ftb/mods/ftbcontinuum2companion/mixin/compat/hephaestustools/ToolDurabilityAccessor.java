package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.hephaestustools;

import com.titammods.hephaestus_tools.effect.WearCause;
import com.titammods.hephaestus_tools.tools.helper.ToolDurability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ToolDurability.class, remap = false)
public interface ToolDurabilityAccessor {
    @Accessor("CAUSE")
    static ThreadLocal<WearCause> continuum2$cause() {
        throw new AssertionError();
    }
}
