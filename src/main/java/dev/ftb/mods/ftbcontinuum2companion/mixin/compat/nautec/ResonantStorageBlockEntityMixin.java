package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nautec;

import com.breakinblocks.nautec.content.resonantstorage.ResonantStorage;
import com.breakinblocks.nautec.content.resonantstorage.ResonantStorageBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.nautec.NautecEraZones;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ResonantStorageBlockEntity.class, remap = false)
public abstract class ResonantStorageBlockEntityMixin {
    @WrapOperation(
            method = "store",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/breakinblocks/nautec/content/resonantstorage/ResonantStorage;get(Lnet/minecraft/server/MinecraftServer;)Lcom/breakinblocks/nautec/content/resonantstorage/ResonantStorage;"))
    private ResonantStorage continuum2$storageForEra(MinecraftServer server, Operation<ResonantStorage> original) {
        if (!NautecEraZones.active()) {
            return original.call(server);
        }
        return NautecEraZones.resonantStorage(server, ((BlockEntity) (Object) this).getLevel());
    }
}
