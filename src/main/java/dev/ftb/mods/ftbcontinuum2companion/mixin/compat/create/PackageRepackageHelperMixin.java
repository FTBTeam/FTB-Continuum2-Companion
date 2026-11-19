package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.create;

import com.simibubi.create.content.logistics.BigItemStack;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packager.InventorySummary;
import com.simibubi.create.content.logistics.packager.repackager.PackageRepackageHelper;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = PackageRepackageHelper.class, remap = false)
public abstract class PackageRepackageHelperMixin {
    @Inject(method = "repackBasedOnRecipes", at = @At("HEAD"), cancellable = true)
    private void continuum2$repackOnlyWhatArrived(
            InventorySummary summary,
            PackageOrderWithCrafts order,
            String address,
            RandomSource r,
            CallbackInfoReturnable<List<BigItemStack>> cir) {
        if (order.orderedCrafts().isEmpty()) {
            cir.setReturnValue(List.of());
            return;
        }
        List<BigItemStack> packages = new ArrayList<>();
        for (PackageOrderWithCrafts.CraftingEntry craftingEntry : order.orderedCrafts()) {
            List<BigItemStack> stacks = craftingEntry.pattern().stacks();
            int packagesToCreate = 0;
            for (int i = 0; i < craftingEntry.count(); i++) {
                List<ItemStack> taken = new ArrayList<>();
                boolean complete = true;
                for (BigItemStack required : stacks) {
                    if (required.stack.isEmpty()) {
                        continue;
                    }
                    if (summary.getCountOf(required.stack) <= 0) {
                        complete = false;
                        break;
                    }
                    summary.add(required.stack, -1);
                    taken.add(required.stack);
                }
                if (!complete) {
                    for (ItemStack stack : taken) {
                        summary.add(stack, 1);
                    }
                    break;
                }
                packagesToCreate++;
            }
            if (packagesToCreate <= 0) {
                continue;
            }
            ItemStackHandler target = new ItemStackHandler(PackageItem.SLOTS);
            for (int slot = 0; slot < Math.min(stacks.size(), target.getSlots()); slot++) {
                target.setStackInSlot(slot, stacks.get(slot).stack.copyWithCount(1));
            }
            ItemStack box = PackageItem.containing(target);
            PackageItem.setOrder(box, r.nextInt(), 0, true, 0, true, PackageOrderWithCrafts.singleRecipe(stacks));
            packages.add(new BigItemStack(box, packagesToCreate));
        }
        cir.setReturnValue(packages);
    }
}
