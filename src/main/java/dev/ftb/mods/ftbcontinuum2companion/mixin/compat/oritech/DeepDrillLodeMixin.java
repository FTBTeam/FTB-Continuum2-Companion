package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.oritech;

import dev.ftb.mods.ftbcontinuum2companion.tori.MeteorRecipe;
import dev.ftb.mods.ftbcontinuum2companion.tori.MeteoricLodeBlockEntity;
import dev.ftb.mods.ftbcontinuum2companion.tori.Tori;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rearth.oritech.api.item.containers.SimpleInventoryStorage;
import rearth.oritech.block.entity.interaction.DeepDrillEntity;

@Mixin(value = DeepDrillEntity.class, remap = false)
public abstract class DeepDrillLodeMixin {
    @Shadow
    @Final
    public List<Block> targetedOre;

    @Shadow
    @Final
    public SimpleInventoryStorage inventory;

    @Shadow
    private BlockPos getCenter(int offset) {
        throw new AssertionError();
    }

    @Inject(method = "craftResult", at = @At("HEAD"), cancellable = true)
    private void continuum2$drillLode(Level level, BlockPos pos, CallbackInfo ci) {
        if (!(level instanceof ServerLevel server) || !targetedOre.contains(Tori.LODE.get())) {
            return;
        }
        ci.cancel();
        List<MeteoricLodeBlockEntity> lodes = new ArrayList<>();
        BlockPos center = getCenter(-1);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y >= -2; y--) {
                    BlockPos at = center.offset(x, y, z);
                    BlockState state = level.getBlockState(at);
                    if (state.is(Tori.LODE.get())) {
                        if (level.getBlockEntity(at) instanceof MeteoricLodeBlockEntity lode && lode.charge() > 0) {
                            lodes.add(lode);
                        }
                        break;
                    }
                    if (!state.isAir()) {
                        break;
                    }
                }
            }
        }
        if (lodes.isEmpty()) {
            return;
        }
        MeteoricLodeBlockEntity lode = lodes.get(level.random.nextInt(lodes.size()));
        RecipeHolder<MeteorRecipe> holder = lode.recipe(server).orElse(null);
        if (holder == null) {
            return;
        }
        ItemStack out = lode.roll(holder.value(), level.random);
        if (out.isEmpty() || inventory.insert(out.copy(), true) < out.getCount()) {
            return;
        }
        inventory.insert(out, false);
        lode.spend(server, holder.value());
    }
}
