package dev.ftb.mods.ftbcontinuum2companion.dino;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** An animal whose rider rides the animated saddle rather than the entity, wherever the animation has put it. */
public interface SaddledDino {
    /**
     * The saddle as the renderer last drew it, with the animal facing yaw zero: where it is, and which way is up
     * out of it. The turn is left out because the seat is written on the frame and read on the tick, and a yaw a
     * frame old swings the rider off the saddle by the length of the lever the moment the animal turns.
     */
    record Seat(Vec3 offset, Vec3 up) {}

    /** Null off the client and until the animal has been drawn once, where the rest attachment stands in. */
    void setSeat(@Nullable Seat seat);

    @Nullable
    Seat getSeat();

    @Nullable
    static Seat of(@Nullable Entity entity) {
        return entity instanceof SaddledDino dino ? dino.getSeat() : null;
    }
}
