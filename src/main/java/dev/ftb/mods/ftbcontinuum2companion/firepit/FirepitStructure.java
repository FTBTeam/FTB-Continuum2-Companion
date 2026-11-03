package dev.ftb.mods.ftbcontinuum2companion.firepit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class FirepitStructure {
    public static final int MIN_SIZE = 3;
    public static final int MAX_SIZE = 9;

    public enum Requirement {
        HULL,
        FLOOR,
        CHAMBER
    }

    public record Slot(BlockPos pos, Requirement requirement) {}

    public record Size(int width, int depth, int height) {}

    private FirepitStructure() {}

    public static List<RecipeHolder<FirepitRecipe>> recipes(Level level) {
        return level.getRecipeManager().getAllRecipesFor(FirepitRegistries.FIREPIT_RECIPE_TYPE.get());
    }

    public static boolean isSupportedDimension(int dimension) {
        return dimension >= MIN_SIZE && dimension <= MAX_SIZE;
    }

    public static int minOffset(int dimension) {
        return -(dimension / 2);
    }

    public static int maxOffset(int dimension) {
        return minOffset(dimension) + dimension - 1;
    }

    public static List<Slot> slots(BlockPos origin, Size size) {
        int width = size.width(), depth = size.depth(), height = size.height();
        if (!isSupportedDimension(width) || !isSupportedDimension(depth) || !isSupportedDimension(height)) {
            throw new IllegalArgumentException("Unsupported firepit dimensions: " + width + "x" + depth + "x" + height);
        }
        int minX = minOffset(width), maxX = maxOffset(width), minZ = minOffset(depth), maxZ = maxOffset(depth);
        List<Slot> slots = new ArrayList<>();
        for (int x = minX + 1; x <= maxX - 1; x++)
            for (int z = minZ + 1; z <= maxZ - 1; z++)
                if (x != 0 || z != 0) slots.add(new Slot(origin.offset(x, 0, z), Requirement.HULL));
        for (int y = -1; y >= -(height - 2); y--)
            for (int x = minX; x <= maxX; x++)
                for (int z = minZ; z <= maxZ; z++) {
                    boolean perimeter = x == minX || x == maxX || z == minZ || z == maxZ;
                    slots.add(new Slot(origin.offset(x, y, z), perimeter ? Requirement.HULL : Requirement.CHAMBER));
                }
        for (int x = minX; x <= maxX; x++)
            for (int z = minZ; z <= maxZ; z++)
                slots.add(new Slot(origin.offset(x, -(height - 1), z), Requirement.FLOOR));
        return slots;
    }

    public static boolean satisfies(
            BlockState state, Requirement requirement, List<RecipeHolder<FirepitRecipe>> recipes) {
        return switch (requirement) {
            case HULL -> state.is(FirepitRegistries.FIREPIT_HULL);
            case FLOOR -> state.is(FirepitRegistries.FIREPIT_FLOOR);
            case CHAMBER -> state.isAir() || findRecipe(state, recipes) != null;
        };
    }

    public static boolean isValid(Level level, BlockPos origin, Size size, List<RecipeHolder<FirepitRecipe>> recipes) {
        if (!level.getBlockState(origin).is(FirepitRegistries.FIREPIT.get())) return false;
        for (Slot slot : slots(origin, size))
            if (!satisfies(level.getBlockState(slot.pos()), slot.requirement(), recipes)) return false;
        return true;
    }

    public static Size bestCandidate(Level level, BlockPos origin, List<RecipeHolder<FirepitRecipe>> recipes) {
        Size best = new Size(MIN_SIZE, MIN_SIZE, MIN_SIZE);
        int bestScore = Integer.MIN_VALUE;
        for (int width = MIN_SIZE; width <= MAX_SIZE; width++)
            for (int depth = MIN_SIZE; depth <= MAX_SIZE; depth++)
                for (int height = MIN_SIZE; height <= MAX_SIZE; height++) {
                    Size size = new Size(width, depth, height);
                    int score = 0;
                    boolean complete = true;
                    for (Slot slot : slots(origin, size)) {
                        BlockState state = level.getBlockState(slot.pos());
                        boolean ok = satisfies(state, slot.requirement(), recipes);
                        complete &= ok;
                        if (slot.requirement() == Requirement.CHAMBER) {
                            if (!ok) score -= 2;
                        } else if (ok) {
                            score++;
                        } else if (!state.isAir()) {
                            score -= 2;
                        }
                    }
                    if (complete) score += 100_000;
                    if (score > bestScore) {
                        bestScore = score;
                        best = size;
                    }
                }
        return best;
    }

    public static FirepitRecipe findRecipe(BlockState state, List<RecipeHolder<FirepitRecipe>> recipes) {
        ItemStack input = new ItemStack(state.getBlock().asItem());
        if (input.isEmpty()) return null;
        return recipes.stream()
                .map(RecipeHolder::value)
                .filter(recipe -> recipe.ingredient().test(input))
                .findFirst()
                .orElse(null);
    }
}
