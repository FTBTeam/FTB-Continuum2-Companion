package dev.ftb.mods.ftbcontinuum2companion.firepit;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FirepitBlockEntity extends BlockEntity {
    private static final int MIN_SIZE = 3;
    private static final int MAX_SIZE = 9;
    private boolean running;
    private int selectedWidth;
    private int selectedDepth;
    private int selectedHeight;
    private int elapsed;
    private int totalDuration;
    private List<InputPosition> occupiedInputs = List.of();

    private record InputPosition(int x, int y, int z) {}

    private Component lastFailure = Component.literal("Firepit: idle");

    public FirepitBlockEntity(BlockPos pos, BlockState state) {
        super(FirepitRegistries.FIREPIT_BE.get(), pos, state);
    }

    public static <T extends BlockEntity> void serverTick(Level level, BlockPos pos, BlockState state, T entity) {
        if (entity instanceof FirepitBlockEntity firepit) firepit.tickServer((ServerLevel) level);
    }

    public static <T extends BlockEntity> void clientTick(Level level, BlockPos pos, BlockState state, T entity) {
        if (!(entity instanceof FirepitBlockEntity) || !state.getValue(FirepitBlock.LIT)) return;
        if (level.random.nextInt(5) == 0)
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + .5, pos.getY() + 1.0, pos.getZ() + .5, 0, .04, 0);
        if (level.random.nextInt(8) == 0)
            level.addParticle(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 0, .02, 0);
    }

    public boolean start() {
        if (running) {
            lastFailure = Component.literal("Firepit: already working");
            return false;
        }
        if (!(level instanceof ServerLevel serverLevel)) return false;
        List<RecipeHolder<FirepitRecipe>> recipes =
                serverLevel.getRecipeManager().getAllRecipesFor(FirepitRegistries.FIREPIT_RECIPE_TYPE.get());
        int width = 0, depth = 0, height = 0;
        for (int candidateWidth = MAX_SIZE; candidateWidth >= MIN_SIZE && width == 0; candidateWidth--) {
            for (int candidateDepth = MAX_SIZE; candidateDepth >= MIN_SIZE && width == 0; candidateDepth--) {
                for (int candidateHeight = MAX_SIZE; candidateHeight >= MIN_SIZE; candidateHeight--) {
                    if (isStructureValid(serverLevel, candidateWidth, candidateDepth, candidateHeight, recipes)
                            && !scanInputs(serverLevel, candidateWidth, candidateDepth, candidateHeight)
                                    .isEmpty()) {
                        width = candidateWidth;
                        depth = candidateDepth;
                        height = candidateHeight;
                        break;
                    }
                }
            }
        }
        if (width == 0) {
            lastFailure = Component.literal("Firepit: no matching recipe or valid structure");
            return false;
        }
        running = true;
        selectedWidth = width;
        selectedDepth = depth;
        selectedHeight = height;
        elapsed = 0;
        occupiedInputs = scanInputs(serverLevel, width, depth, height);
        totalDuration = durationForInputCount(occupiedInputs.size());
        setLit(true);
        setChanged();
        return true;
    }

    private void tickServer(ServerLevel serverLevel) {
        if (!running) return;
        if (!isSupportedDimension(selectedWidth)
                || !isSupportedDimension(selectedDepth)
                || !isSupportedDimension(selectedHeight)) {
            cancel();
            return;
        }
        List<RecipeHolder<FirepitRecipe>> recipes =
                serverLevel.getRecipeManager().getAllRecipesFor(FirepitRegistries.FIREPIT_RECIPE_TYPE.get());
        if (!isStructureValid(serverLevel, selectedWidth, selectedDepth, selectedHeight, recipes)
                || !scanInputs(serverLevel, selectedWidth, selectedDepth, selectedHeight)
                        .equals(occupiedInputs)
                || elapsed >= totalDuration) {
            cancel();
            return;
        }
        elapsed++;
        if (elapsed >= totalDuration) complete(serverLevel, recipes);
        else if (elapsed % 20 == 0) setChanged();
    }

    private void complete(ServerLevel serverLevel, List<RecipeHolder<FirepitRecipe>> recipes) {
        if (!isStructureValid(serverLevel, selectedWidth, selectedDepth, selectedHeight, recipes)
                || !scanInputs(serverLevel, selectedWidth, selectedDepth, selectedHeight)
                        .equals(occupiedInputs)) {
            cancel();
            return;
        }
        for (InputPosition input : occupiedInputs) {
            BlockPos inputPos = worldPosition.offset(input.x(), input.y(), input.z());
            FirepitRecipe recipe = findRecipe(serverLevel.getBlockState(inputPos), recipes);
            if (recipe == null) throw new IllegalStateException("Firepit input lost its recipe at " + inputPos);
            serverLevel.setBlock(inputPos, recipe.resultBlock().defaultBlockState(), 3);
        }
        running = false;
        selectedWidth = 0;
        selectedDepth = 0;
        selectedHeight = 0;
        elapsed = 0;
        totalDuration = 0;
        occupiedInputs = List.of();
        setLit(false);
        setChanged();
    }

    private void cancel() {
        running = false;
        selectedWidth = 0;
        selectedDepth = 0;
        selectedHeight = 0;
        elapsed = 0;
        totalDuration = 0;
        occupiedInputs = List.of();
        lastFailure = Component.literal("Firepit: idle");
        setLit(false);
        setChanged();
    }

    private void setLit(boolean lit) {
        if (level != null) level.setBlock(worldPosition, getBlockState().setValue(FirepitBlock.LIT, lit), 3);
    }

    private boolean isStructureValid(
            ServerLevel level, int width, int depth, int height, List<RecipeHolder<FirepitRecipe>> recipes) {
        if (!isSupportedDimension(width) || !isSupportedDimension(depth) || !isSupportedDimension(height)) {
            throw new IllegalArgumentException("Unsupported firepit dimensions: " + width + "x" + depth + "x" + height);
        }
        if (!level.getBlockState(worldPosition).is(FirepitRegistries.FIREPIT.get())) return false;
        int minX = minOffset(width), maxX = maxOffset(width), minZ = minOffset(depth), maxZ = maxOffset(depth);
        for (int x = minX; x <= maxX; x++)
            for (int z = minZ; z <= maxZ; z++) {
                if (!level.getBlockState(worldPosition.offset(x, -(height - 1), z))
                        .is(FirepitRegistries.FIREPIT_FLOOR)) return false;
            }
        for (int y = -1; y >= -(height - 2); y--) {
            for (int x = minX; x <= maxX; x++)
                for (int z = minZ; z <= maxZ; z++) {
                    BlockState state = level.getBlockState(worldPosition.offset(x, y, z));
                    boolean perimeter = x == minX || x == maxX || z == minZ || z == maxZ;
                    if (perimeter && !state.is(FirepitRegistries.FIREPIT_HULL)) return false;
                    if (!perimeter && !state.isAir() && findRecipe(state, recipes) == null) return false;
                }
        }
        for (int x = minX + 1; x <= maxX - 1; x++)
            for (int z = minZ + 1; z <= maxZ - 1; z++) {
                if ((x != 0 || z != 0)
                        && !level.getBlockState(worldPosition.offset(x, 0, z)).is(FirepitRegistries.FIREPIT_HULL))
                    return false;
            }
        return true;
    }

    private List<InputPosition> scanInputs(ServerLevel level, int width, int depth, int height) {
        List<InputPosition> inputs = new ArrayList<>();
        for (int y = -1; y >= -(height - 2); y--)
            for (int x = minOffset(width) + 1; x <= maxOffset(width) - 1; x++) {
                for (int z = minOffset(depth) + 1; z <= maxOffset(depth) - 1; z++)
                    if (!level.getBlockState(worldPosition.offset(x, y, z)).isAir())
                        inputs.add(new InputPosition(x, y, z));
            }
        return List.copyOf(inputs);
    }

    private static boolean isSupportedDimension(int dimension) {
        return dimension >= MIN_SIZE && dimension <= MAX_SIZE;
    }

    private static int minOffset(int dimension) {
        return -(dimension / 2);
    }

    private static int maxOffset(int dimension) {
        return minOffset(dimension) + dimension - 1;
    }

    private FirepitRecipe findRecipe(BlockState state, List<RecipeHolder<FirepitRecipe>> recipes) {
        ItemStack input = new ItemStack(state.getBlock().asItem());
        return recipes.stream()
                .map(RecipeHolder::value)
                .filter(recipe -> recipe.ingredient().test(input))
                .findFirst()
                .orElse(null);
    }

    private int durationForInputCount(int inputCount) {
        if (inputCount < 1) throw new IllegalArgumentException("Firepit requires at least one occupied input block");
        double duration = CompanionConfig.firepitBaseDuration()
                + (double) CompanionConfig.firepitAdditionalBlockTime() * (inputCount - 1);
        return Math.max(50, (int) Math.floor(duration / 50.0D) * 50);
    }

    public Component status() {
        return running
                ? Component.literal("Firepit: " + elapsed + "/" + totalDuration + " ticks, outer " + selectedWidth + "x"
                        + selectedDepth + "x" + selectedHeight + ", occupied " + occupiedInputs.size())
                : lastFailure;
    }

    public void writeJadeData(CompoundTag data) {
        data.putBoolean("Running", running);
        data.putInt("Elapsed", elapsed);
        data.putInt("Duration", totalDuration);
        data.putInt("Width", running ? selectedWidth : 0);
        data.putInt("Depth", running ? selectedDepth : 0);
        data.putInt("Height", running ? selectedHeight : 0);
        data.putInt("Occupied", occupiedInputs.size());
        ListTag inputs = new ListTag();
        for (InputPosition input : occupiedInputs) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("x", input.x());
            entry.putInt("y", input.y());
            entry.putInt("z", input.z());
            inputs.add(entry);
        }
        data.put("OccupiedInputs", inputs);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag firepit = new CompoundTag();
        CompoundTag size = new CompoundTag();
        size.putInt("width", selectedWidth);
        size.putInt("depth", selectedDepth);
        size.putInt("height", selectedHeight);
        firepit.put("size", size);
        firepit.putBoolean("running", running);
        firepit.putInt("elapsed", elapsed);
        firepit.putInt("duration", totalDuration);
        ListTag inputs = new ListTag();
        for (InputPosition input : occupiedInputs) {
            CompoundTag position = new CompoundTag();
            position.putInt("x", input.x());
            position.putInt("y", input.y());
            position.putInt("z", input.z());
            inputs.add(position);
        }
        firepit.put("occupied", inputs);
        tag.put("firepit", firepit);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (!tag.contains("firepit", Tag.TAG_COMPOUND)) {
            running = false;
            occupiedInputs = List.of();
            return;
        }
        CompoundTag firepit = tag.getCompound("firepit");
        CompoundTag size = firepit.getCompound("size");
        running = firepit.getBoolean("running");
        selectedWidth = size.getInt("width");
        selectedDepth = size.getInt("depth");
        selectedHeight = size.getInt("height");
        elapsed = firepit.getInt("elapsed");
        totalDuration = firepit.getInt("duration");
        ListTag inputs = firepit.getList("occupied", Tag.TAG_COMPOUND);
        List<InputPosition> loaded = new ArrayList<>();
        for (int index = 0; index < inputs.size(); index++) {
            CompoundTag position = inputs.getCompound(index);
            loaded.add(new InputPosition(position.getInt("x"), position.getInt("y"), position.getInt("z")));
        }
        occupiedInputs = List.copyOf(loaded);
        if (running
                && (!isSupportedDimension(selectedWidth)
                        || !isSupportedDimension(selectedDepth)
                        || !isSupportedDimension(selectedHeight))) {
            running = false;
            selectedWidth = 0;
            selectedDepth = 0;
            selectedHeight = 0;
            elapsed = 0;
            totalDuration = 0;
            occupiedInputs = List.of();
        }
    }
}
