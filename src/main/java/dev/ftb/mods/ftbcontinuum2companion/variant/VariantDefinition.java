package dev.ftb.mods.ftbcontinuum2companion.variant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ftb.mods.ftbeconomy.api.resource.Shipment;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public record VariantDefinition(
        String shop, String name, ItemStack icon, int chrononCost, Optional<String> stage, List<Offer> offers) {
    public static final int MAX_OFFERS = 10;

    public static final Codec<VariantDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("shop").forGetter(VariantDefinition::shop),
                    Codec.STRING.fieldOf("name").forGetter(VariantDefinition::name),
                    ItemStack.SINGLE_ITEM_CODEC
                            .optionalFieldOf("icon", new ItemStack(Items.ENDER_EYE))
                            .forGetter(VariantDefinition::icon),
                    Codec.intRange(0, 1_000_000)
                            .optionalFieldOf("chronon_cost", 500)
                            .forGetter(VariantDefinition::chrononCost),
                    Codec.STRING.optionalFieldOf("stage").forGetter(VariantDefinition::stage),
                    Offer.CODEC.listOf().fieldOf("offers").forGetter(VariantDefinition::offers))
            .apply(instance, VariantDefinition::new));

    public record Offer(List<Shipment> offering, List<Shipment> asking, Optional<String> stage) {
        public static final Codec<Offer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        Shipment.CODEC.listOf().fieldOf("offering").forGetter(Offer::offering),
                        Shipment.CODEC.listOf().fieldOf("asking").forGetter(Offer::asking),
                        Codec.STRING.optionalFieldOf("stage").forGetter(Offer::stage))
                .apply(instance, Offer::new));
    }
}
