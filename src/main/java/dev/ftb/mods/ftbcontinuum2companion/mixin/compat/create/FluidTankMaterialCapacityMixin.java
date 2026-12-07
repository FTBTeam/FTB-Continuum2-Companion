package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = FluidTankBlockEntity.class, remap = false)
public abstract class FluidTankMaterialCapacityMixin {
    private static final Map<ResourceLocation, Integer> CONTINUUM2_BUCKETS = Map.of(
            ResourceLocation.fromNamespaceAndPath("tfmg", "cast_iron_fluid_tank"), 120,
            ResourceLocation.fromNamespaceAndPath("tfmg", "steel_fluid_tank"), 160,
            ResourceLocation.fromNamespaceAndPath("tfmg", "aluminum_fluid_tank"), 320);

    @Redirect(
            method = {"createInventory", "applyFluidTankSize", "read", "getTankSize"},
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/simibubi/create/content/fluids/tank/FluidTankBlockEntity;getCapacityMultiplier()I"),
            require = 4)
    private int continuum2$materialCapacity() {
        Integer buckets = CONTINUUM2_BUCKETS.get(BuiltInRegistries.BLOCK.getKey(
                ((BlockEntity) (Object) this).getBlockState().getBlock()));
        return buckets == null ? FluidTankBlockEntity.getCapacityMultiplier() : buckets * 1000;
    }
}
