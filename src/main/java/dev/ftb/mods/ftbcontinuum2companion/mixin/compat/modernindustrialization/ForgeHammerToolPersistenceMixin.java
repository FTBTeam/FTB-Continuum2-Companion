package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.modernindustrialization;

import aztech.modern_industrialization.blocks.forgehammer.ForgeHammerBlock;
import aztech.modern_industrialization.blocks.forgehammer.ForgeHammerScreenHandler;
import dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization.ForgeHammerToolStore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ForgeHammerScreenHandler.class, remap = false)
public abstract class ForgeHammerToolPersistenceMixin {
    @Shadow
    @Final
    private ContainerLevelAccess context;

    @Shadow
    @Final
    public Slot tool;

    @Inject(
            method =
                    "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At("TAIL"),
            require = 1)
    private void continuum2$loadStoredTool(
            int syncId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        if (!(inventory.player instanceof ServerPlayer)) {
            return;
        }
        context.execute((level, pos) -> {
            if (level instanceof ServerLevel serverLevel) {
                ItemStack stored = ForgeHammerToolStore.get(serverLevel).take(pos);
                if (!stored.isEmpty()) {
                    tool.set(stored);
                }
            }
        });
    }

    @Inject(method = "removed", at = @At("HEAD"), require = 1)
    private void continuum2$storeTool(Player player, CallbackInfo ci) {
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        context.execute((level, pos) -> {
            ItemStack stack = tool.getItem();
            if (stack.isEmpty()
                    || !(level instanceof ServerLevel serverLevel)
                    || !(level.getBlockState(pos).getBlock() instanceof ForgeHammerBlock)) {
                return;
            }
            if (ForgeHammerToolStore.get(serverLevel).store(pos, stack)) {
                tool.container.removeItemNoUpdate(tool.getContainerSlot());
            }
        });
    }
}
