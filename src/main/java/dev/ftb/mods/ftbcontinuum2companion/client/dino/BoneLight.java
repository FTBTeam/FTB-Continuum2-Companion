package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Lights a limb where the limb is. One packed light for a whole entity is fine for an animal that fits in
 * its own block, and wrong for a wing that reaches six blocks out of the body's. Each anchor bone samples
 * the light around its own point and hands it down to its children, so the rest of the rig costs nothing.
 */
final class BoneLight {
    private final Map<String, RigPoint> anchors = new HashMap<>();
    private final Matrix4f entityOrigin = new Matrix4f();
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

    @Nullable
    private Level level;

    private Vec3 origin = Vec3.ZERO;
    private int entityLight;
    private boolean onFire;

    BoneLight(RigPoint... points) {
        for (RigPoint point : points) {
            anchors.put(point.boneName(), point);
        }
    }

    void beginRender(PoseStack poseStack, Entity entity, float partialTick, int packedLight) {
        entityOrigin.set(poseStack.last().pose());
        level = entity.level();
        origin = entity.getPosition(partialTick);
        entityLight = packedLight;
        onFire = entity.isOnFire();
    }

    int forBone(PoseStack poseStack, GeoBone bone, int packedLight) {
        RigPoint anchor = anchors.get(bone.getName());
        if (anchor == null || level == null) {
            return packedLight;
        }
        return sample(origin.add(anchor.measure(poseStack, bone, entityOrigin)));
    }

    /**
     * Trilinear across the eight block centres around the point, skipping the ones no light can sit in, so a
     * limb crossing a lit edge fades over it instead of stepping. The result keeps its fraction: packed light
     * carries sixteen units per level and the lightmap is filtered, so a level and a half reaches the screen.
     */
    private int sample(Vec3 point) {
        double x = point.x - 0.5;
        double y = point.y - 0.5;
        double z = point.z - 0.5;
        int baseX = Mth.floor(x);
        int baseY = Mth.floor(y);
        int baseZ = Mth.floor(z);
        float fracX = (float) (x - baseX);
        float fracY = (float) (y - baseY);
        float fracZ = (float) (z - baseZ);
        float block = 0.0F;
        float sky = 0.0F;
        float total = 0.0F;

        for (int corner = 0; corner < 8; corner++) {
            float weight = ((corner & 1) == 0 ? 1.0F - fracX : fracX)
                    * ((corner & 2) == 0 ? 1.0F - fracY : fracY)
                    * ((corner & 4) == 0 ? 1.0F - fracZ : fracZ);
            if (weight <= 0.0F) {
                continue;
            }
            probe.set(baseX + (corner & 1), baseY + (corner >> 1 & 1), baseZ + (corner >> 2 & 1));
            BlockState state = level.getBlockState(probe);
            if (state.isSolidRender(level, probe)) {
                continue;
            }
            block += weight
                    * Math.max(level.getBrightness(LightLayer.BLOCK, probe), state.getLightEmission(level, probe));
            sky += weight * level.getBrightness(LightLayer.SKY, probe);
            total += weight;
        }

        if (total <= 0.0F) {
            return entityLight;
        }
        return pack(onFire ? 15.0F : block / total) | pack(sky / total) << 16;
    }

    private static int pack(float light) {
        return Mth.clamp(Math.round(light * 16.0F), 0, LightTexture.FULL_BLOCK);
    }
}
