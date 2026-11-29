package dev.ftb.mods.ftbcontinuum2companion.client.drone;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.drone.AbstractDrone;
import dev.ftb.mods.ftbcontinuum2companion.drone.DroneContent;
import dev.ftb.mods.ftbcontinuum2companion.drone.corrupted.CorruptedMobs;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public final class DroneRenderers {
    private DroneRenderers() {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
                DroneContent.SENTINEL.get(),
                ctx -> new Renderer<>(
                        ctx,
                        new DroneModel<>("sentinel", List.of("hack_module"), List.of("mandible_l", "mandible_r")),
                        0.45F));
        event.registerEntityRenderer(
                DroneContent.SABOTEUR.get(),
                ctx -> new Renderer<>(
                        ctx, new DroneModel<>("saboteur", List.of("legs_folded", "probe"), List.of("legs")), 0.25F));
        event.registerEntityRenderer(
                DroneContent.PARASITE.get(),
                ctx -> new Renderer<>(ctx, new DroneModel<>("parasite", List.of("tool_head"), List.of("clamp")), 0.3F));
        corrupted(event, CorruptedMobs.COW.get(), ctx -> {
            CowRenderer r = new CowRenderer(ctx) {
                @Override
                public ResourceLocation getTextureLocation(Cow entity) {
                    return texture("corrupted_cow");
                }
            };
            r.addLayer(new Eyes<>(r, "corrupted_cow"));
            return r;
        });
        corrupted(event, CorruptedMobs.PIG.get(), ctx -> {
            PigRenderer r = new PigRenderer(ctx) {
                @Override
                public ResourceLocation getTextureLocation(Pig entity) {
                    return texture("corrupted_pig");
                }
            };
            r.addLayer(new Eyes<>(r, "corrupted_pig"));
            return r;
        });
        corrupted(event, CorruptedMobs.SHEEP.get(), ctx -> {
            SheepRenderer r = new SheepRenderer(ctx) {
                @Override
                public ResourceLocation getTextureLocation(Sheep entity) {
                    return texture("corrupted_sheep");
                }
            };
            r.addLayer(new Eyes<>(r, "corrupted_sheep"));
            return r;
        });
        corrupted(event, CorruptedMobs.CHICKEN.get(), ctx -> {
            ChickenRenderer r = new ChickenRenderer(ctx) {
                @Override
                public ResourceLocation getTextureLocation(Chicken entity) {
                    return texture("corrupted_chicken");
                }
            };
            r.addLayer(new Eyes<>(r, "corrupted_chicken"));
            return r;
        });
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T extends Entity> void corrupted(
            EntityRenderersEvent.RegisterRenderers event,
            EntityType<T> type,
            java.util.function.Function<EntityRendererProvider.Context, EntityRenderer<?>> factory) {
        event.registerEntityRenderer(type, (EntityRendererProvider) ctx -> factory.apply(ctx));
    }

    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "textures/entity/" + name + ".png");
    }

    static final class Renderer<T extends AbstractDrone> extends GeoEntityRenderer<T> {
        Renderer(EntityRendererProvider.Context ctx, DroneModel<T> model, float shadow) {
            super(ctx, model);
            shadowRadius = shadow;
            addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        @Override
        protected float getDeathMaxRotation(T animatable) {
            return 0.0F;
        }
    }

    static final class Eyes<T extends Mob, M extends EntityModel<T>> extends EyesLayer<T, M> {
        private final RenderType type;

        Eyes(RenderLayerParent<T, M> parent, String name) {
            super(parent);
            this.type = RenderType.eyes(texture(name + "_eyes"));
        }

        @Override
        public RenderType renderType() {
            return type;
        }
    }
}
