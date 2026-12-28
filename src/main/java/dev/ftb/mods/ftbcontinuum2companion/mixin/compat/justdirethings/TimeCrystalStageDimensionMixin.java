package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.justdirethings;

import com.direwolf20.justdirethings.common.blocks.resources.TimeCrystalBuddingBlock;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TimeCrystalBuddingBlock.class, remap = false)
public abstract class TimeCrystalStageDimensionMixin {
    @WrapOperation(
            method = "canAdvanceToCustom",
            at = @At(value = "INVOKE", target = "Ljava/util/List;contains(Ljava/lang/Object;)Z"))
    private boolean continuum2$matchEraOrDimensionTypeTag(
            List<?> dimensions,
            Object dimension,
            Operation<Boolean> original,
            @Local(argsOnly = true) Level level) {
        if (original.call(dimensions, dimension)) {
            return true;
        }
        Optional<Era> era = TimeVaultEras.eraFor(level);
        for (Object entry : dimensions) {
            if (!(entry instanceof String text)) {
                continue;
            }
            if (text.startsWith("@")) {
                if (era.isPresent() && era.get().id().equals(text.substring(1))) {
                    return true;
                }
            } else if (text.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(text.substring(1));
                if (id != null
                        && level.dimensionTypeRegistration()
                                .is(TagKey.create(Registries.DIMENSION_TYPE, id))) {
                    return true;
                }
            }
        }
        return false;
    }
}
