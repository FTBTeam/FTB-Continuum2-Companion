package dev.ftb.mods.ftbcontinuum2companion.client.dino;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.ftb.mods.ftbcontinuum2companion.dino.SaddledDino;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;

/**
 * Stands the rider on the saddle rather than on the world. The rider already sits wherever the animation has put
 * the saddle, but sits upright on it: a back pitched thirty degrees into a climb then swallows the player, and the
 * same back pitched the other way into a dive drops out from under them.
 */
public final class RiderLean {
    /** Live only between the two events of one player's render, which do not nest. */
    private static boolean leaning;

    private RiderLean() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RiderLean::onRenderPre);
        NeoForge.EVENT_BUS.addListener(RiderLean::onRenderPost);
    }

    private static void onRenderPre(RenderPlayerEvent.Pre event) {
        leaning = false;
        if (event.isCanceled() || !(event.getEntity().getVehicle() instanceof LivingEntity mount)) {
            return;
        }
        SaddledDino.Seat seat = SaddledDino.of(mount);
        if (seat == null || seat.up().lengthSqr() < 0.5) {
            return;
        }
        // The saddle is measured with the animal facing yaw zero, and drawn at the yaw the renderer lerps to.
        float yaw = Mth.rotLerp(event.getPartialTick(), mount.yBodyRotO, mount.yBodyRot);
        Vec3 up = seat.up().yRot(-yaw * Mth.DEG_TO_RAD);
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        // The shortest turn standing the rider on that axis: the saddle's pitch and its bank, and no twist of its
        // own, which would fight the yaw the rider aims with.
        poseStack.mulPose(new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, (float) up.x, (float) up.y, (float) up.z));
        leaning = true;
    }

    private static void onRenderPost(RenderPlayerEvent.Post event) {
        if (leaning) {
            event.getPoseStack().popPose();
            leaning = false;
        }
    }
}
