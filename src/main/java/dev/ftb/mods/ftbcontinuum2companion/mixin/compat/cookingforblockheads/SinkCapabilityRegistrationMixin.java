package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.cookingforblockheads;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ICapabilityProvider;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.blay09.mods.cookingforblockheads.NeoForgeCookingForBlockheads", remap = false)
public abstract class SinkCapabilityRegistrationMixin {
    @Unique
    private static final ResourceLocation continuum2$SINK =
            ResourceLocation.fromNamespaceAndPath("cookingforblockheads", "sink");

    @WrapWithCondition(
            method = "registerCapabilities",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/neoforged/neoforge/capabilities/RegisterCapabilitiesEvent;registerBlockEntity(Lnet/neoforged/neoforge/capabilities/BlockCapability;Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/neoforged/neoforge/capabilities/ICapabilityProvider;)V"),
            require = 1)
    private boolean continuum2$skipSinkFluidHandler(
            RegisterCapabilitiesEvent event,
            BlockCapability<?, ?> capability,
            BlockEntityType<?> type,
            ICapabilityProvider<?, ?, ?> provider) {
        return capability != Capabilities.FluidHandler.BLOCK
                || !continuum2$SINK.equals(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type));
    }
}
