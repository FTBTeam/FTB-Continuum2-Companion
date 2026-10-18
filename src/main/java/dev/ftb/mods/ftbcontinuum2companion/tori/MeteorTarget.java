package dev.ftb.mods.ftbcontinuum2companion.tori;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record MeteorTarget(ResourceKey<Level> dimension, BlockPos pos) {
    public static final Codec<MeteorTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(MeteorTarget::dimension),
                    BlockPos.CODEC.fieldOf("pos").forGetter(MeteorTarget::pos))
            .apply(instance, MeteorTarget::new));
    public static final StreamCodec<ByteBuf, MeteorTarget> STREAM_CODEC = StreamCodec.composite(
            ResourceKey.streamCodec(Registries.DIMENSION),
            MeteorTarget::dimension,
            BlockPos.STREAM_CODEC,
            MeteorTarget::pos,
            MeteorTarget::new);
}
