package dev.ftb.mods.ftbcontinuum2companion.dino;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface SaddledDino {
    record Seat(Vec3 offset, Vec3 up) {}

    void setSeat(@Nullable Seat seat);

    @Nullable
    Seat getSeat();

    @Nullable
    static Seat of(@Nullable Entity entity) {
        return entity instanceof SaddledDino dino ? dino.getSeat() : null;
    }
}
