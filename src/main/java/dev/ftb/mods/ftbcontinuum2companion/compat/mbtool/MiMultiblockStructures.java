package dev.ftb.mods.ftbcontinuum2companion.compat.mbtool;

import aztech.modern_industrialization.compat.rei.machines.ReiMachineRecipes;
import aztech.modern_industrialization.machines.multiblocks.ShapeMatcher;
import aztech.modern_industrialization.machines.multiblocks.ShapeTemplate;
import aztech.modern_industrialization.machines.multiblocks.SimpleMember;
import com.mojang.logging.LogUtils;
import dev.ftb.mods.ftbcontinuum2companion.FTBContinuum2Companion;
import igentuman.mbtool.util.InitMbtoolStructuresEvent;
import igentuman.mbtool.util.MultiblockStructure;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

public final class MiMultiblockStructures {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ID_PREFIX = "mi_";
    private static final boolean INCLUDE_CONTROLLER = true;
    private static final Direction FRONT = Direction.SOUTH;

    /** Lang key ({@code mbtool.structure.<name>}) to the display name, filled as shapes are converted. */
    private static final Map<String, Component> DISPLAY_NAMES = new ConcurrentHashMap<>();

    private MiMultiblockStructures() {}

    /** The display name for an MI structure's lang key, or null when the key is not one of ours. */
    public static String displayName(String langKey) {
        Component name = DISPLAY_NAMES.get(langKey);
        return name == null ? null : name.getString();
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(InitMbtoolStructuresEvent.class, MiMultiblockStructures::onInit);
    }

    private static void onInit(InitMbtoolStructuresEvent event) {
        Set<String> taken = new HashSet<>();
        for (MultiblockStructure existing : event.structures) {
            taken.add(existing.getName());
        }

        int added = 0;
        for (ReiMachineRecipes.MultiblockShape entry : ReiMachineRecipes.multiblockShapes) {
            try {
                MultiblockStructure structure = convert(entry);
                if (structure == null || !taken.add(structure.getName())) {
                    continue;
                }
                event.structures.add(structure);
                added++;
            } catch (RuntimeException e) {
                LOGGER.warn("[mbtool] could not convert the MI shape for {}", entry.machine(), e);
            }
        }
        LOGGER.info("[mbtool] added {} Modern Industrialization multiblock(s) to Multi Builder Tool", added);
    }

    private static MultiblockStructure convert(ReiMachineRecipes.MultiblockShape entry) {
        ShapeTemplate template = entry.shapeTemplate();
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

        if (INCLUDE_CONTROLLER) {
            Block controller = BuiltInRegistries.BLOCK.get(entry.machine());
            if (controller != null && controller != net.minecraft.world.level.block.Blocks.AIR) {
                blocks.put(BlockPos.ZERO, controller.defaultBlockState());
            }
        }

        for (Map.Entry<BlockPos, SimpleMember> member : template.simpleMembers.entrySet()) {
            BlockState state = member.getValue().getPreviewState();
            if (state != null && !state.isAir()) {
                BlockPos pos = ShapeMatcher.toWorldPos(BlockPos.ZERO, FRONT, member.getKey());
                blocks.putIfAbsent(pos, state.rotate(Rotation.CLOCKWISE_180));
            }
        }
        if (blocks.isEmpty()) {
            return null;
        }

        String name = structureName(entry);
        DISPLAY_NAMES.put("mbtool.structure." + name, displayComponent(entry));
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                FTBContinuum2Companion.MOD_ID, "mi/" + name.substring(ID_PREFIX.length()));
        return new MultiblockStructure(location, toStructureNbt(blocks, name, location), name);
    }

    private static Component displayComponent(ReiMachineRecipes.MultiblockShape entry) {
        Block controller = BuiltInRegistries.BLOCK.get(entry.machine());
        Component base = controller == net.minecraft.world.level.block.Blocks.AIR
                ? Component.literal(entry.machine().getPath())
                : controller.getName();
        String alternative = entry.alternative();
        if (alternative != null && !alternative.isBlank()) {
            return Component.empty().append(base).append(" (" + alternative + ")");
        }
        return base;
    }

    /** {@code mi_<machine path>}, plus the alternative's label when a machine has more than one shape. */
    private static String structureName(ReiMachineRecipes.MultiblockShape entry) {
        String name = ID_PREFIX + entry.machine().getPath();
        String alternative = entry.alternative();
        if (alternative != null && !alternative.isBlank()) {
            name += "_" + alternative.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        }
        return name;
    }

    /** Builds the same compound a vanilla structure block would save, shifted so every position is >= 0. */
    private static CompoundTag toStructureNbt(
            Map<BlockPos, BlockState> blocks, String name, ResourceLocation location) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : blocks.keySet()) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        List<BlockState> palette = new ArrayList<>();
        ListTag blockList = new ListTag();
        for (Map.Entry<BlockPos, BlockState> block : blocks.entrySet()) {
            int stateIndex = palette.indexOf(block.getValue());
            if (stateIndex < 0) {
                stateIndex = palette.size();
                palette.add(block.getValue());
            }
            BlockPos pos = block.getKey();
            ListTag posTag = new ListTag();
            posTag.add(IntTag.valueOf(pos.getX() - minX));
            posTag.add(IntTag.valueOf(pos.getY() - minY));
            posTag.add(IntTag.valueOf(pos.getZ() - minZ));

            CompoundTag blockTag = new CompoundTag();
            blockTag.put("pos", posTag);
            blockTag.putInt("state", stateIndex);
            blockList.add(blockTag);
        }

        ListTag paletteTag = new ListTag();
        for (BlockState state : palette) {
            paletteTag.add(NbtUtils.writeBlockState(state));
        }

        ListTag sizeTag = new ListTag();
        sizeTag.add(IntTag.valueOf(maxX - minX + 1));
        sizeTag.add(IntTag.valueOf(maxY - minY + 1));
        sizeTag.add(IntTag.valueOf(maxZ - minZ + 1));

        CompoundTag root = new CompoundTag();
        root.put("size", sizeTag);
        root.put("palette", paletteTag);
        root.put("blocks", blockList);
        root.put("entities", new ListTag());
        root.putInt(
                "DataVersion",
                SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        root.putString("StructureName", name);
        root.putString("StructureLocation", location.toString());
        return root;
    }
}
