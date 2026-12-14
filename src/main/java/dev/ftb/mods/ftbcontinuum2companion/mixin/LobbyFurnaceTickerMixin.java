package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.ftb.mods.ftbcontinuum2companion.travel.LobbyFurnace;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelChunk.class)
public abstract class LobbyFurnaceTickerMixin {
    @Unique
    private static final ResourceLocation continuum2$LOBBY =
            ResourceLocation.fromNamespaceAndPath("ftbteambases", "lobby");

    @Shadow
    protected abstract <T extends BlockEntity> void updateBlockEntityTicker(T blockEntity);

    @ModifyExpressionValue(
            method = "updateBlockEntityTicker",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/block/state/BlockState;getTicker(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/entity/BlockEntityType;)Lnet/minecraft/world/level/block/entity/BlockEntityTicker;"))
    @Nullable
    private <T extends BlockEntity> BlockEntityTicker<T> continuum2$sleepLobbyFurnaces(
            @Nullable BlockEntityTicker<T> ticker, T blockEntity) {
        LevelChunk chunk = (LevelChunk) (Object) this;
        if (ticker == null
                || !(chunk.getLevel() instanceof ServerLevel level)
                || !level.dimension().location().equals(continuum2$LOBBY)
                || !(blockEntity instanceof LobbyFurnace furnace)) {
            return ticker;
        }
        Class<?> type = blockEntity.getClass();
        if (type != FurnaceBlockEntity.class
                && type != BlastFurnaceBlockEntity.class
                && type != SmokerBlockEntity.class) {
            return ticker;
        }
        boolean sleeping = furnace.continuum2$sleepIfIdle(() -> {
            if (!blockEntity.isRemoved() && chunk.getBlockEntities().get(blockEntity.getBlockPos()) == blockEntity) {
                updateBlockEntityTicker(blockEntity);
            }
        });
        return sleeping ? null : ticker;
    }
}
