package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.rftoolsbuilder;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import mcjty.rftoolsbuilder.modules.builder.blocks.BuilderTileEntity;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BuilderTileEntity.class, remap = false)
public abstract class BuilderTileEntityMixin {
    @WrapOperation(
            method = "tickServer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lmcjty/lib/varia/LevelTools;getLevel(Lnet/minecraft/world/level/Level;Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/server/level/ServerLevel;"))
    private ServerLevel continuum2$blockCrossEraChamber(
            Level current, ResourceKey<Level> target, Operation<ServerLevel> original) {
        if (CompanionConfig.rftoolsBuilderEraGate() && EraChecks.crossesEras(current, target)) {
            return null;
        }
        return original.call(current, target);
    }
}
