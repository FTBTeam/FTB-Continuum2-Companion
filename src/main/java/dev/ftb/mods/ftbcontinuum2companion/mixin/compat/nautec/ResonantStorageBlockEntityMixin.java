package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.nautec;

import com.breakinblocks.nautec.content.resonantstorage.ResonantChannel;
import com.breakinblocks.nautec.content.resonantstorage.ResonantCisternBlockEntity;
import com.breakinblocks.nautec.content.resonantstorage.ResonantStorage;
import com.breakinblocks.nautec.content.resonantstorage.ResonantStorageBlockEntity;
import com.breakinblocks.nautec.content.resonantstorage.ResonantStore;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ftb.mods.ftbcontinuum2companion.compat.nautec.CrossEraFluidStore;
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
        BlockEntity self = (BlockEntity) (Object) this;
        return NautecEraZones.resonantStorage(server, self.getLevel(), self instanceof ResonantCisternBlockEntity);
    }

    @WrapOperation(
            method = "store",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/breakinblocks/nautec/content/resonantstorage/ResonantStorageBlockEntity;createStore(Lcom/breakinblocks/nautec/content/resonantstorage/ResonantStorage;Lcom/breakinblocks/nautec/content/resonantstorage/ResonantChannel;)Lcom/breakinblocks/nautec/content/resonantstorage/ResonantStore;"))
    private ResonantStore continuum2$markCrossEra(
            ResonantStorageBlockEntity self,
            ResonantStorage storage,
            ResonantChannel channel,
            Operation<ResonantStore> original) {
        ResonantStore store = original.call(self, storage, channel);
        if (store instanceof CrossEraFluidStore fluids) {
            fluids.continuum2$setCrossEra(NautecEraZones.sharesFluidsAcrossEras(self.getLevel()));
        }
        return store;
    }
}
