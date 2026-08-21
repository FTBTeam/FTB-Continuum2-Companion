package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.integratedterminals;

import java.util.Objects;
import java.util.Set;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import dev.ftb.mods.ftbcontinuum2companion.compat.integratedterminals.TerminalGroups;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import net.neoforged.neoforge.server.ServerLifecycleHooks;

import org.cyclops.cyclopscore.inventory.ItemLocation;
import org.cyclops.integrateddynamics.api.part.PartPos;
import org.cyclops.integrateddynamics.part.PartTypeConnectorOmniDirectional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "org.cyclops.integratedterminals.item.ItemTerminalStoragePortable", remap = false)
public abstract class TerminalStoragePortableMixin {
    @Unique
    private static final Logger continuum2$LOGGER =
        LoggerFactory.getLogger(TerminalStoragePortableMixin.class);

    @Inject(method = "openGuiForItemIndex", at = @At("HEAD"), cancellable = true)
    private void continuum2$blockCrossEraTerminal(Level level, ServerPlayer player,
                                                  ItemLocation itemLocation, CallbackInfo ci) {
        if (!CompanionConfig.integratedDynamicsEraGate() || player == null || itemLocation == null) {
            return;
        }
        ItemStack stack = itemLocation.getItemStack(player);
        int group = TerminalGroups.groupIdOf(stack);
        if (group == TerminalGroups.NO_GROUP) {
            return;
        }
        Set<PartPos> positions = PartTypeConnectorOmniDirectional.LOADED_GROUPS.getPositions(group);
        if (positions == null || positions.isEmpty()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        String playerEra = EraChecks.eraOf(server, player.level().dimension());
        for (PartPos pos : positions) {
            if (Objects.equals(playerEra, EraChecks.eraOf(server, pos.getPos().getLevelKey()))) {
                return;
            }
        }
        continuum2$LOGGER.info("[era] refused portable storage terminal for group {}: no position in {}",
            group, player.level().dimension().location());
        ci.cancel();
    }
}
