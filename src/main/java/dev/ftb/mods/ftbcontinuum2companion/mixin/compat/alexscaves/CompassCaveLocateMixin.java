package dev.ftb.mods.ftbcontinuum2companion.mixin.compat.alexscaves;

import dev.ftb.mods.ftbcontinuum2companion.compat.alexscaves.AlexsCavesLocator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.chaosthedude.naturescompass.util.BiomeSearchWorker", remap = false)
public abstract class CompassCaveLocateMixin {
    @Shadow
    private ServerLevel level;

    @Shadow
    private ResourceLocation biomeKey;

    @Shadow
    private BlockPos startPos;

    @Shadow
    private ItemStack stack;

    @Shadow
    private List<BlockPos> prevPos;

    @Shadow
    private int x;

    @Shadow
    private int z;

    @Shadow
    private int samples;

    @Shadow
    private void succeed() {}

    @Shadow
    private void fail() {}

    @Inject(method = "start", at = @At("HEAD"), cancellable = true)
    private void continuum2$locateCaveBiome(CallbackInfo ci) {
        if (biomeKey == null || !"alexscaves".equals(biomeKey.getNamespace()) || stack.isEmpty()) {
            return;
        }
        ci.cancel();
        AlexsCavesLocator.Result result = AlexsCavesLocator.find(level, startPos, biomeKey, prevPos);
        if (result == null) {
            fail();
            return;
        }
        x = result.pos().getX();
        z = result.pos().getZ();
        samples = result.samples();
        prevPos.add(result.pos());
        succeed();
    }
}
