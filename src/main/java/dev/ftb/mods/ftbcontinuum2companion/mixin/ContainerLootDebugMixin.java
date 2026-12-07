package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.WorldgenRescue;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RandomizableContainerBlockEntity.class)
public abstract class ContainerLootDebugMixin {
    @Inject(method = "setLootTable(Lnet/minecraft/resources/ResourceKey;)V", at = @At("HEAD"))
    private void continuum2$logLootCleared(ResourceKey<LootTable> table, CallbackInfo ci) {
        if (table != null || !CompanionConfig.debugLostCitiesLoot()) {
            return;
        }
        RandomizableContainerBlockEntity self = (RandomizableContainerBlockEntity) (Object) this;
        ResourceKey<LootTable> old = self.getLootTable();
        if (old != null && old.location().getNamespace().equals("lostcities")) {
            WorldgenRescue.LOGGER.warn(
                    "[loot-debug] loot table {} cleared at {} level {}",
                    old.location(),
                    self.getBlockPos(),
                    self.getLevel() == null
                            ? "none"
                            : self.getLevel().dimension().location(),
                    new Throwable("trace"));
        }
    }
}
