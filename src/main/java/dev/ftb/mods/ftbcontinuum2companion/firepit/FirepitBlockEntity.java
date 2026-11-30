package dev.ftb.mods.ftbcontinuum2companion.firepit;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FirepitBlockEntity extends BlockEntity {
    private static final int MIN_SIZE = FirepitStructure.MIN_SIZE;
    private static final int MAX_SIZE = FirepitStructure.MAX_SIZE;
    private static final int VALIDATE_INTERVAL = 10;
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
        if (elapsed >= totalDuration) {
            cancel();
            return;
        }
        if (elapsed % VALIDATE_INTERVAL == 0) {
            List<RecipeHolder<FirepitRecipe>> recipes = FirepitStructure.recipes(serverLevel);
            if (!isStructureValid(serverLevel, selectedWidth, selectedDepth, selectedHeight, recipes)
                    || !scanInputs(serverLevel, selectedWidth, selectedDepth, selectedHeight)
                            .equals(occupiedInputs)) {
                cancel();
                return;
            }
        }
        elapsed++;
        if (elapsed >= totalDuration) complete(serverLevel, FirepitStructure.recipes(serverLevel));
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
        return FirepitStructure.isValid(level, worldPosition, new FirepitStructure.Size(width, depth, height), recipes);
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
        return FirepitStructure.isSupportedDimension(dimension);
    }

    private static int minOffset(int dimension) {
        return FirepitStructure.minOffset(dimension);
    }

    private static int maxOffset(int dimension) {
        return FirepitStructure.maxOffset(dimension);
    }

    private FirepitRecipe findRecipe(BlockState state, List<RecipeHolder<FirepitRecipe>> recipes) {
        return FirepitStructure.findRecipe(state, recipes);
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
        if (!running || !(level instanceof ServerLevel serverLevel)) return;
        List<RecipeHolder<FirepitRecipe>> recipes = FirepitStructure.recipes(serverLevel);
        Map<String, CompoundTag> pairs = new LinkedHashMap<>();
        for (InputPosition input : occupiedInputs) {
            BlockState state = serverLevel.getBlockState(worldPosition.offset(input.x(), input.y(), input.z()));
            FirepitRecipe recipe = findRecipe(state, recipes);
            if (recipe == null) continue;
            String in = BuiltInRegistries.ITEM.getKey(state.getBlock().asItem()).toString();
            String out =
                    BuiltInRegistries.ITEM.getKey(recipe.result().getItem()).toString();
            CompoundTag pair = pairs.computeIfAbsent(in + ">" + out, key -> {
                CompoundTag entry = new CompoundTag();
                entry.putString("In", in);
                entry.putString("Out", out);
                return entry;
            });
            pair.putInt("Count", pair.getInt("Count") + 1);
        }
        ListTag list = new ListTag();
        list.addAll(pairs.values());
        data.put("Pairs", list);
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
