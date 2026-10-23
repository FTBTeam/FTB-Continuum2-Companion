package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.dino.GallimimusEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class GallimimusSaddleLayer extends GeoRenderLayer<GallimimusEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CompanionRegistries.NAMESPACE, "textures/entity/gallimimus_saddle.png");

    public GallimimusSaddleLayer(GeoRenderer<GallimimusEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            GallimimusEntity animatable,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay) {
        if (!animatable.isSaddled()) {
            return;
        }
        RenderType saddleType = RenderType.entityCutoutNoCull(TEXTURE);
        getRenderer()
                .reRender(
                        bakedModel,
                        poseStack,
                        bufferSource,
                        animatable,
                        saddleType,
                        bufferSource.getBuffer(saddleType),
                        partialTick,
                        packedLight,
                        packedOverlay,
                        0xFFFFFFFF);
    }
}
