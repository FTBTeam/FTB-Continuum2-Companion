package dev.ftb.mods.ftbcontinuum2companion.client.augment;

import com.mojang.blaze3d.platform.InputConstants;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentAttributes;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentMovement;
import dev.ftb.mods.ftbcontinuum2companion.augment.AugmentNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class AugmentClient {
    private static final double DASH_STRENGTH = 1.2;
    private static final double DASH_LIFT = 0.2;

    public static final KeyMapping AIR_DASH = new KeyMapping(
            "key.continuum2.air_dash", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.categories.continuum2");

    private static boolean jumpWasDown;
    private static boolean wasGrounded = true;
    private static int jumpsUsed;
    private static int dashesUsed;
    private static long dashReadyAt;

    private AugmentClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(AIR_DASH));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, AugmentClient::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            jumpWasDown = false;
            wasGrounded = true;
            jumpsUsed = 0;
            dashesUsed = 0;
            dashReadyAt = 0L;
            while (AIR_DASH.consumeClick()) {}
            return;
        }
        boolean grounded = AugmentMovement.isGrounded(player);
        if (grounded) {
            jumpsUsed = 0;
            dashesUsed = 0;
        }
        while (AIR_DASH.consumeClick()) {
            tryAirDash(player);
        }
        boolean jumpDown = mc.options.keyJump.isDown();
        if (jumpDown && !jumpWasDown && !wasGrounded && mc.screen == null) {
            tryExtraJump(player);
        }
        jumpWasDown = jumpDown;
        wasGrounded = grounded;
    }

    private static boolean isAirborne(LocalPlayer player) {
        return !AugmentMovement.isGrounded(player)
                && !player.isFallFlying()
                && !player.getAbilities().flying
                && !player.isPassenger()
                && !player.isSpectator();
    }

    private static void tryExtraJump(LocalPlayer player) {
        int allowed = (int) AugmentAttributes.value(player, AugmentAttributes.EXTRA_JUMPS);
        if (allowed <= 0 || jumpsUsed >= allowed || !isAirborne(player)) {
            return;
        }
        jumpsUsed++;
        player.jumpFromGround();
        PacketDistributor.sendToServer(new AugmentNetwork.Action(AugmentNetwork.DOUBLE_JUMP));
    }

    private static void tryAirDash(LocalPlayer player) {
        int allowed = (int) AugmentAttributes.value(player, AugmentAttributes.AIR_DASH);
        long now = player.level().getGameTime();
        if (allowed <= 0 || dashesUsed >= allowed || now < dashReadyAt || !isAirborne(player)) {
            return;
        }
        Vec3 look = player.getLookAngle();
        Vec3 horizontal = new Vec3(look.x, 0.0, look.z);
        if (horizontal.lengthSqr() < 1.0E-4) {
            horizontal = Vec3.directionFromRotation(0.0F, player.getYRot());
        }
        horizontal = horizontal.normalize();
        dashesUsed++;
        dashReadyAt = now + AugmentMovement.AIR_DASH_COOLDOWN;
        player.setDeltaMovement(
                horizontal.x * DASH_STRENGTH,
                Math.max(player.getDeltaMovement().y, DASH_LIFT),
                horizontal.z * DASH_STRENGTH);
        PacketDistributor.sendToServer(new AugmentNetwork.Action(AugmentNetwork.AIR_DASH));
    }
}
