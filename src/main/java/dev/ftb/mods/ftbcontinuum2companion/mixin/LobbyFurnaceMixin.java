package dev.ftb.mods.ftbcontinuum2companion.mixin;

import dev.ftb.mods.ftbcontinuum2companion.travel.LobbyFurnace;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class LobbyFurnaceMixin extends BaseContainerBlockEntity implements LobbyFurnace {
    @Shadow
    int litTime;

    @Shadow
    int cookingProgress;

    @Unique
    @Nullable
    private Runnable continuum2$resumeTicker;

    protected LobbyFurnaceMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Unique
    private boolean continuum2$idle() {
        return litTime == 0 && cookingProgress == 0 && isEmpty();
    }

    @Override
    public boolean continuum2$sleepIfIdle(Runnable resumeTicker) {
        if (!continuum2$idle()) {
            return false;
        }
        continuum2$resumeTicker = resumeTicker;
        return true;
    }

    // Component placement writes directly into the list, bypassing the inventory setters.
    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        continuum2$resumeIfNeeded();
    }

    // Menus and automation use setItem, and /data uses loadAdditional.
    @Inject(
            method = {"setItem", "setItems", "loadAdditional"},
            at = @At("RETURN"))
    private void continuum2$wakeWhenChanged(CallbackInfo ci) {
        continuum2$resumeIfNeeded();
    }

    @Unique
    private void continuum2$resumeIfNeeded() {
        if (continuum2$resumeTicker != null && !continuum2$idle()) {
            Runnable resume = continuum2$resumeTicker;
            continuum2$resumeTicker = null;
            resume.run();
        }
    }
}
