package dev.ftb.mods.ftbcontinuum2companion.timevault.menu;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record EraSummary(String id, int order, String nameKey, int color) {
    public static final StreamCodec<ByteBuf, EraSummary> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            EraSummary::id,
            ByteBufCodecs.VAR_INT,
            EraSummary::order,
            ByteBufCodecs.STRING_UTF8,
            EraSummary::nameKey,
            ByteBufCodecs.INT,
            EraSummary::color,
            EraSummary::new);

    public static EraSummary of(Era era) {
        return new EraSummary(era.id(), era.order(), era.nameKey(), era.color());
    }

    public Era toEra() {
        return new Era(id, order, nameKey, color, List.of(), List.of(), List.of(), List.of());
    }
}
