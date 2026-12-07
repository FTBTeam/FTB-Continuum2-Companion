package dev.ftb.mods.ftbcontinuum2companion.drone;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

public final class DroneRecipes {
    public static final Supplier<RecipeSerializer<InstallModule>> INSTALL_MODULE =
            CompanionRegistries.RECIPE_SERIALIZERS.register(
                    "drone_install_module", () -> new SimpleCraftingRecipeSerializer<>(InstallModule::new));
    public static final Supplier<RecipeSerializer<Repair>> REPAIR = CompanionRegistries.RECIPE_SERIALIZERS.register(
            "drone_repair", () -> new SimpleCraftingRecipeSerializer<>(Repair::new));

    private DroneRecipes() {}

    static void init() {}

    public static List<RecipeHolder<CraftingRecipe>> displayRecipes() {
        List<RecipeHolder<CraftingRecipe>> out = new ArrayList<>();
        for (Item broken : List.of(
                DroneContent.BROKEN_SENTINEL.get(),
                DroneContent.BROKEN_SABOTEUR.get(),
                DroneContent.BROKEN_PARASITE.get())) {
            Ingredient scrap = Ingredient.of(DroneContent.DRONE_SCRAP.get());
            out.add(display(
                    "repair/" + BuiltInRegistries.ITEM.getKey(broken).getPath(),
                    new ItemStack(repaired(broken)),
                    Ingredient.of(broken),
                    scrap,
                    scrap,
                    Ingredient.of(circuitFor(broken))));
        }
        addInstalls(out, DroneContent.SABOTEUR_ITEM.get(), DroneContent.SABOTEUR_MODULES);
        addInstalls(out, DroneContent.PARASITE_ITEM.get(), DroneContent.PARASITE_MODULES);
        return out;
    }

    private static void addInstalls(List<RecipeHolder<CraftingRecipe>> out, Item drone, List<String> modules) {
        for (String effect : modules) {
            ItemStack result = new ItemStack(drone);
            CompoundTag module = new CompoundTag();
            module.putString("Effect", effect);
            DroneModules.write(result, module);
            out.add(display(
                    "install/" + BuiltInRegistries.ITEM.getKey(drone).getPath() + "/" + effect,
                    result,
                    Ingredient.of(drone),
                    Ingredient.of(DroneContent.MODULES.get(effect).get())));
        }
    }

    private static RecipeHolder<CraftingRecipe> display(String path, ItemStack result, Ingredient... inputs) {
        return new RecipeHolder<>(
                ResourceLocation.fromNamespaceAndPath(CompanionRegistries.NAMESPACE, "jei/drone/" + path),
                new ShapelessRecipe("", CraftingBookCategory.MISC, result, NonNullList.of(Ingredient.EMPTY, inputs)));
    }

    private static boolean takesModule(Item drone, String effect) {
        if (drone == DroneContent.SABOTEUR_ITEM.get()) {
            return DroneContent.SABOTEUR_MODULES.contains(effect);
        }
        if (drone == DroneContent.PARASITE_ITEM.get()) {
            return DroneContent.PARASITE_MODULES.contains(effect);
        }
        return false;
    }

    private static Item repaired(Item broken) {
        if (broken == DroneContent.BROKEN_SENTINEL.get()) {
            return DroneContent.SENTINEL_ITEM.get();
        }
        if (broken == DroneContent.BROKEN_SABOTEUR.get()) {
            return DroneContent.SABOTEUR_ITEM.get();
        }
        if (broken == DroneContent.BROKEN_PARASITE.get()) {
            return DroneContent.PARASITE_ITEM.get();
        }
        return null;
    }

    private static Item circuitFor(Item broken) {
        String id = broken == DroneContent.BROKEN_SENTINEL.get()
                ? "modern_industrialization:processing_unit"
                : "modern_industrialization:digital_circuit";
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    public static final class InstallModule extends CustomRecipe {
        public InstallModule(CraftingBookCategory category) {
            super(category);
        }

        private static ItemStack[] find(CraftingInput input) {
            ItemStack drone = ItemStack.EMPTY;
            ItemStack module = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.getItem() instanceof DroneItem && drone.isEmpty()) {
                    drone = stack;
                } else if (stack.getItem() instanceof DroneModuleItem && module.isEmpty()) {
                    module = stack;
                } else {
                    return null;
                }
            }
            if (drone.isEmpty()
                    || module.isEmpty()
                    || !takesModule(drone.getItem(), ((DroneModuleItem) module.getItem()).effect())) {
                return null;
            }
            return new ItemStack[] {drone, module};
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return find(input) != null;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack[] found = find(input);
            if (found == null) {
                return ItemStack.EMPTY;
            }
            ItemStack out = found[0].copyWithCount(1);
            CompoundTag module = new CompoundTag();
            module.putString("Effect", ((DroneModuleItem) found[1].getItem()).effect());
            DroneModules.write(out, module);
            return out;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 2;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return INSTALL_MODULE.get();
        }
    }

    public static final class Repair extends CustomRecipe {
        public Repair(CraftingBookCategory category) {
            super(category);
        }

        private static ItemStack broken(CraftingInput input) {
            ItemStack broken = ItemStack.EMPTY;
            int scrap = 0;
            int circuits = 0;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (stack.getItem() instanceof BrokenDroneItem && broken.isEmpty()) {
                    broken = stack;
                } else if (stack.is(DroneContent.DRONE_SCRAP.get())) {
                    scrap++;
                } else {
                    circuits++;
                }
            }
            if (broken.isEmpty() || scrap != 2 || circuits != 1) {
                return null;
            }
            Item circuit = circuitFor(broken.getItem());
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (!stack.isEmpty()
                        && !(stack.getItem() instanceof BrokenDroneItem)
                        && !stack.is(DroneContent.DRONE_SCRAP.get())
                        && !stack.is(circuit)) {
                    return null;
                }
            }
            return broken;
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return broken(input) != null;
        }

        @Override
        public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
            ItemStack broken = broken(input);
            if (broken == null) {
                return ItemStack.EMPTY;
            }
            Item item = repaired(broken.getItem());
            if (item == null) {
                return ItemStack.EMPTY;
            }
            ItemStack out = new ItemStack(item);
            DroneModules.write(out, DroneModules.read(broken));
            return out;
        }

        @Override
        public boolean canCraftInDimensions(int width, int height) {
            return width * height >= 4;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return REPAIR.get();
        }
    }
}
