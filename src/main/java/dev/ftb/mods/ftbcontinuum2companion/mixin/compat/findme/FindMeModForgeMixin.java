package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.findme;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.buuz135.findme.forge.FindMeModForge", remap = false)
public abstract class FindMeModForgeMixin {
    @WrapOperation(
            method = "canBlockBeInteracted",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/neoforged/bus/api/IEventBus;post(Lnet/neoforged/bus/api/Event;)Lnet/neoforged/bus/api/Event;"),
            require = 1)
    private static Event continuum2$probeWithEmptyHand(IEventBus bus, Event event, Operation<Event> original) {
        if (!(event instanceof PlayerInteractEvent.RightClickBlock click)) {
            return original.call(bus, event);
        }
        Player player = click.getEntity();
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty()) {
            return original.call(bus, event);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        try {
            return original.call(bus, event);
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
        }
    }
}
