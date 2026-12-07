package dev.ftb.mods.ftbcontinuum2companion.tori;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public record MeteorRecipe(
        Component name,
        ItemStack icon,
        long eu,
        int duration,
        int chronons,
        int radius,
        float explosionPower,
        List<Part> composition,
        Optional<Block> core)
        implements Recipe<RecipeInput> {
    public static final RecipeType<MeteorRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return "meteor";
        }
    };

    public record Part(Block block, int weight) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Part::block),
                        ExtraCodecs.POSITIVE_INT.fieldOf("weight").forGetter(Part::weight))
                .apply(instance, Part::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Part> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(net.minecraft.core.registries.Registries.BLOCK),
                Part::block,
                ByteBufCodecs.VAR_INT,
                Part::weight,
                Part::new);
    }

    public int totalWeight() {
        return composition.stream().mapToInt(Part::weight).sum();
    }

    public BlockState pick(RandomSource random) {
        int roll = random.nextInt(totalWeight());
        for (Part part : composition) {
            roll -= part.weight();
            if (roll < 0) {
                return part.block().defaultBlockState();
            }
        }
        return composition.getLast().block().defaultBlockState();
    }

    public long totalEu() {
        return eu * duration;
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return icon.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return icon;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Tori.METEOR_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE;
    }

    public static final class Serializer implements RecipeSerializer<MeteorRecipe> {
        private static final MapCodec<MeteorRecipe> CODEC = RecordCodecBuilder.<MeteorRecipe>mapCodec(
                        instance -> instance.group(
                                        ComponentSerialization.CODEC
                                                .fieldOf("name")
                                                .forGetter(MeteorRecipe::name),
                                        ItemStack.CODEC.fieldOf("icon").forGetter(MeteorRecipe::icon),
                                        Codec.LONG.fieldOf("eu").forGetter(MeteorRecipe::eu),
                                        ExtraCodecs.POSITIVE_INT
                                                .fieldOf("duration")
                                                .forGetter(MeteorRecipe::duration),
                                        ExtraCodecs.NON_NEGATIVE_INT
                                                .fieldOf("chronons")
                                                .forGetter(MeteorRecipe::chronons),
                                        Codec.intRange(1, 16).fieldOf("radius").forGetter(MeteorRecipe::radius),
                                        Codec.floatRange(0, 8)
                                                .optionalFieldOf("explosion_power", 2.0F)
                                                .forGetter(MeteorRecipe::explosionPower),
                                        Part.CODEC
                                                .listOf()
                                                .fieldOf("composition")
                                                .forGetter(MeteorRecipe::composition),
                                        BuiltInRegistries.BLOCK
                                                .byNameCodec()
                                                .optionalFieldOf("core")
                                                .forGetter(MeteorRecipe::core))
                                .apply(instance, MeteorRecipe::new))
                .validate(recipe -> recipe.eu() <= 0
                        ? DataResult.error(() -> "Meteor recipe eu must be positive")
                        : recipe.composition().isEmpty()
                                ? DataResult.error(() -> "Meteor recipe needs at least one composition entry")
                                : DataResult.success(recipe));
        private static final StreamCodec<RegistryFriendlyByteBuf, Optional<Block>> CORE_STREAM_CODEC =
                ByteBufCodecs.optional(ByteBufCodecs.registry(net.minecraft.core.registries.Registries.BLOCK));
        private static final StreamCodec<RegistryFriendlyByteBuf, MeteorRecipe> STREAM_CODEC = StreamCodec.of(
                (buf, recipe) -> {
                    ComponentSerialization.STREAM_CODEC.encode(buf, recipe.name());
                    ItemStack.STREAM_CODEC.encode(buf, recipe.icon());
                    buf.writeVarLong(recipe.eu());
                    buf.writeVarInt(recipe.duration());
                    buf.writeVarInt(recipe.chronons());
                    buf.writeVarInt(recipe.radius());
                    buf.writeFloat(recipe.explosionPower());
                    Part.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, recipe.composition());
                    CORE_STREAM_CODEC.encode(buf, recipe.core());
                },
                buf -> new MeteorRecipe(
                        ComponentSerialization.STREAM_CODEC.decode(buf),
                        ItemStack.STREAM_CODEC.decode(buf),
                        buf.readVarLong(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readVarInt(),
                        buf.readFloat(),
                        Part.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                        CORE_STREAM_CODEC.decode(buf)));

        @Override
        public MapCodec<MeteorRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MeteorRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
