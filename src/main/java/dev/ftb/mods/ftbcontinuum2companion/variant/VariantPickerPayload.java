package dev.ftb.mods.ftbcontinuum2companion.variant;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public record VariantPickerPayload(int chronons, List<Entry> entries) implements CustomPacketPayload {
    public static final Type<VariantPickerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath("continuum2", "variant_picker"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VariantPickerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            VariantPickerPayload::chronons,
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()),
            VariantPickerPayload::entries,
            VariantPickerPayload::new);

    @Override
    public Type<VariantPickerPayload> type() {
        return TYPE;
    }

    public record Entry(ResourceLocation id, String name, ItemStack icon, int cost) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC,
                Entry::id,
                ByteBufCodecs.STRING_UTF8,
                Entry::name,
                ItemStack.OPTIONAL_STREAM_CODEC,
                Entry::icon,
                ByteBufCodecs.VAR_INT,
                Entry::cost,
                Entry::new);
    }
}
