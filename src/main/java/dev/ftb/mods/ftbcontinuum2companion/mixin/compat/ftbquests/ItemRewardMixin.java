package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.ftbquests;

import dev.architectury.hooks.item.ItemStackHooks;
import dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests.QuestRewardEraGate;
import dev.ftb.mods.ftbquests.quest.reward.ItemReward;
import java.util.List;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ItemReward.class, remap = false)
public abstract class ItemRewardMixin {
    @Redirect(
            method = "claim",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Ldev/architectury/hooks/item/ItemStackHooks;giveItem"
                                            + "(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/item/ItemStack;)V"))
    private void continuum2$holdLaterEraReward(ServerPlayer player, ItemStack stack) {
        ItemStack remainder = QuestRewardEraGate.filter(player, player.level(), stack);
        if (!remainder.isEmpty()) {
            ItemStackHooks.giveItem(player, remainder);
        }
    }

    @Inject(method = "automatedClaimPre", at = @At("RETURN"))
    private void continuum2$holdLaterEraAutomated(
            BlockEntity blockEntity,
            List<ItemStack> items,
            RandomSource random,
            UUID uuid,
            ServerPlayer player,
            CallbackInfoReturnable<Boolean> cir) {
        if (!Boolean.TRUE.equals(cir.getReturnValue()) || items.isEmpty()) {
            return;
        }
        items.replaceAll(
                stack -> QuestRewardEraGate.filter(player, blockEntity == null ? null : blockEntity.getLevel(), stack));
        items.removeIf(ItemStack::isEmpty);
    }
}
