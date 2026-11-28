package dev.ftb.mods.ftbcontinuum2companion.tori;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class Tori {
    private static final boolean MI = ModList.get().isLoaded("modern_industrialization");

    public static final DeferredBlock<ToriBlock> BLOCK = CompanionRegistries.BLOCKS.register(
            "tori",
            () -> new ToriBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(5.0F, 12.0F)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 7)
                    .sound(SoundType.NETHERITE_BLOCK)));

    public static final DeferredItem<BlockItem> ITEM =
            CompanionRegistries.ITEMS.registerSimpleBlockItem(BLOCK, new Item.Properties().rarity(Rarity.EPIC));

    public static final Supplier<DataComponentType<MeteorTarget>> METEOR_TARGET =
            CompanionRegistries.DATA_COMPONENTS.registerComponentType(
                    "meteor_target",
                    builder -> builder.persistent(MeteorTarget.CODEC).networkSynchronized(MeteorTarget.STREAM_CODEC));

    public static final DeferredItem<MeteorTargetingChipItem> CHIP = CompanionRegistries.ITEMS.register(
            "meteor_targeting_chip",
            () -> new MeteorTargetingChipItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final Supplier<BlockEntityType<ToriBlockEntity>> BLOCK_ENTITY =
            CompanionRegistries.BLOCK_ENTITY_TYPES.register(
                    "tori",
                    () -> BlockEntityType.Builder.of(ToriBlockEntity::new, BLOCK.get())
                            .build(null));

    public static final DeferredBlock<MeteoricLodeBlock> LODE = CompanionRegistries.BLOCKS.register(
            "meteoric_lode",
            () -> new MeteoricLodeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .noLootTable()
                    .lightLevel(state -> 5)
                    .sound(SoundType.ANCIENT_DEBRIS)));

    public static final DeferredItem<BlockItem> LODE_ITEM =
            CompanionRegistries.ITEMS.registerSimpleBlockItem(LODE, new Item.Properties().rarity(Rarity.RARE));

    public static final Supplier<BlockEntityType<MeteoricLodeBlockEntity>> LODE_BLOCK_ENTITY =
            CompanionRegistries.BLOCK_ENTITY_TYPES.register(
                    "meteoric_lode",
                    () -> BlockEntityType.Builder.of(MeteoricLodeBlockEntity::new, LODE.get())
                            .build(null));

    public static final Supplier<MenuType<ToriMenu>> MENU =
            CompanionRegistries.MENU_TYPES.register("tori", () -> IMenuTypeExtension.create(ToriMenu::new));

    public static final Supplier<EntityType<MeteorEntity>> METEOR_ENTITY = CompanionRegistries.ENTITY_TYPES.register(
            "meteor",
            () -> EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(32)
                    .updateInterval(1)
                    .fireImmune()
                    .build("continuum2:meteor"));

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeteorRecipe>> METEOR_TYPE =
            CompanionRegistries.RECIPE_TYPES.register("meteor", () -> MeteorRecipe.TYPE);

    public static final DeferredHolder<RecipeSerializer<?>, MeteorRecipe.Serializer> METEOR_SERIALIZER =
            CompanionRegistries.RECIPE_SERIALIZERS.register("meteor", MeteorRecipe.Serializer::new);

    private Tori() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(Tori::registerCapabilities);
        modBus.addListener(MeteorStrikes::registerTickets);
        modBus.addListener(Tori::buildCreativeTabs);
        NeoForge.EVENT_BUS.addListener(MeteorStrikes::tick);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BLOCK_ENTITY.get(), (tori, side) -> tori.chip());
        if (MI) {
            ToriEnergy.registerCapabilities(event);
        }
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ITEM.get());
            event.accept(CHIP.get());
        }
    }

    public static List<RecipeHolder<MeteorRecipe>> meteors(RecipeManager manager) {
        return manager.getAllRecipesFor(METEOR_TYPE.get()).stream()
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .toList();
    }

    public static Optional<RecipeHolder<MeteorRecipe>> meteor(RecipeManager manager, ResourceLocation id) {
        return manager.byKey(id)
                .filter(holder -> holder.value() instanceof MeteorRecipe)
                .map(holder -> new RecipeHolder<>(holder.id(), (MeteorRecipe) holder.value()));
    }

    public static boolean accepts(long eu) {
        return !MI || ToriEnergy.accepts(eu);
    }

    public static Component tierName(long eu) {
        return MI ? ToriEnergy.tierName(eu) : Component.literal(eu + " EU/t");
    }
}
