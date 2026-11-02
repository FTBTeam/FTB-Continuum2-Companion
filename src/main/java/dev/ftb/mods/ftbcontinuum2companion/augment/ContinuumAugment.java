package dev.ftb.mods.ftbcontinuum2companion.augment;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import rearth.oritech.block.entity.augmenter.api.Augment;

public final class ContinuumAugment extends Augment {
    public enum Type {
        MAGNET("magnet", 4),
        SURVEYOR("surveyor", 20),
        FORTUNE_MODE("fortune_mode", 1200),
        SILK_TOUCH_MODE("silk_touch_mode", 1200),
        PRECISION_HARVEST("precision_harvest", 1200);

        private final ResourceLocation id;
        private final int interval;

        Type(String name, int interval) {
            this.id = ResourceLocation.fromNamespaceAndPath("continuum2", name);
            this.interval = interval;
        }

        public ResourceLocation id() {
            return id;
        }

        public static Type byId(ResourceLocation id) {
            for (Type type : values()) {
                if (type.id.equals(id)) {
                    return type;
                }
            }
            return null;
        }
    }

    private final Type type;

    public ContinuumAugment(ResourceLocation id, boolean toggleable, Type type) {
        super(id, toggleable);
        this.type = type;
    }

    public Type type() {
        return type;
    }

    @Override
    public void activate(Player player) {
        if (type == Type.SURVEYOR && player instanceof ServerPlayer serverPlayer) {
            Surveyor.scan(serverPlayer, false);
        }
    }

    @Override
    public void deactivate(Player player) {}

    @Override
    public void refreshServer(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        switch (type) {
            case MAGNET -> AugmentMagnet.pull(serverPlayer);
            case SURVEYOR -> Surveyor.scan(serverPlayer, true);
            default -> {}
        }
    }

    @Override
    public int refreshInterval() {
        return type.interval;
    }
}
