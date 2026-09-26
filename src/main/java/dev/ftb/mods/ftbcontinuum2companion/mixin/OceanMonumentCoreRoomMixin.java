package dev.ftb.mods.ftbcontinuum2companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.structures.OceanMonumentPieces;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(OceanMonumentPieces.OceanMonumentCoreRoom.class)
public abstract class OceanMonumentCoreRoomMixin {
    @ModifyExpressionValue(
            method = "postProcess",
            at =
                    @At(
                            value = "FIELD",
                            opcode = Opcodes.GETSTATIC,
                            target =
                                    "Lnet/minecraft/world/level/block/Blocks;GOLD_BLOCK:Lnet/minecraft/world/level/block/Block;"))
    private Block continuum2$replaceGoldCore(Block original) {
        return Blocks.OXIDIZED_COPPER;
    }
}
