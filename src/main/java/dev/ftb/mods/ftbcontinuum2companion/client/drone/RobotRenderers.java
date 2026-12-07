package dev.ftb.mods.ftbcontinuum2companion.client.drone;

import dev.ftb.mods.ftbcontinuum2companion.robot.Robots;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class RobotRenderers {
    private RobotRenderers() {}

    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Robots.ROBOT_ZOMBIE.get(), ctx -> {
            ZombieRenderer r = new ZombieRenderer(ctx) {
                @Override
                public ResourceLocation getTextureLocation(Zombie entity) {
                    return DroneRenderers.texture("robot_zombie");
                }
            };
            r.addLayer(new DroneRenderers.Eyes<>(r, "robot_zombie"));
            return r;
        });
        event.registerEntityRenderer(Robots.ROBOT_SKELETON.get(), ctx -> {
            SkeletonRenderer<AbstractSkeleton> r = new SkeletonRenderer<>(ctx) {
                @Override
                public ResourceLocation getTextureLocation(AbstractSkeleton entity) {
                    return DroneRenderers.texture("robot_skeleton");
                }
            };
            r.addLayer(new DroneRenderers.Eyes<>(r, "robot_skeleton"));
            return r;
        });
    }
}
