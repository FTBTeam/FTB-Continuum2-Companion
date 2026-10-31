package dev.ftb.mods.ftbcontinuum2companion.command;

import com.google.gson.JsonElement;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.JsonOps;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinDefinition;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeins;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

final class WorldgenCommands {
    private static final int DEFAULT_RADIUS = 8;
    private static final int MAX_RADIUS = 24;
    private static final int CHAT_SAMPLE = 12;
    private static final String FILE_NAME = "continuum2_worldgen_scan.tsv";

    private WorldgenCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("worldgen")
                .then(Commands.literal("scan")
                        .executes(ctx -> scan(ctx.getSource(), DEFAULT_RADIUS))
                        .then(Commands.argument("chunk_radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                .executes(ctx ->
                                        scan(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "chunk_radius")))))
                .then(Commands.literal("cells")
                        .then(Commands.argument("chunk_radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                .executes(ctx ->
                                        cells(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "chunk_radius")))))
                .then(Commands.literal("audit")
                        .executes(ctx -> audit(ctx.getSource(), 0))
                        .then(Commands.literal("reset").executes(ctx -> audit(ctx.getSource(), 1)))
                        .then(Commands.literal("off").executes(ctx -> audit(ctx.getSource(), 2))))
                .then(Commands.literal("features")
                        .executes(ctx -> features(ctx.getSource(), ""))
                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                .executes(ctx ->
                                        features(ctx.getSource(), StringArgumentType.getString(ctx, "filter")))));
    }

    private static int cells(CommandSourceStack source, int radius) {
        ServerLevel level = source.getLevel();
        net.minecraft.world.level.ChunkPos origin =
                new net.minecraft.world.level.ChunkPos(BlockPos.containing(source.getPosition()));
        int grid = dev.ftb.mods.ftbcontinuum2companion.CompanionConfig.oreVeinGridSize();
        java.util.Map<String, Integer> tally = new java.util.TreeMap<>();
        int n = 0;
        for (int cx = origin.x - radius; cx <= origin.x + radius; cx++) {
            if (Math.floorMod(cx, grid) != 0) {
                continue;
            }
            for (int cz = origin.z - radius; cz <= origin.z + radius; cz++) {
                if (Math.floorMod(cz, grid) != 0) {
                    continue;
                }
                String row =
                        dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinFeature.debugCell(level, cx, cz);
                n++;
                source.sendSuccess(() -> Component.literal("  " + row), false);
                String[] bits = row.split("\s+");
                String key = bits.length >= 2 ? bits[1] : "?";
                String pick = row.contains("chose=") ? row.substring(row.indexOf("chose=") + 6) : "none";
                tally.merge(key + " -> " + pick, 1, Integer::sum);
            }
        }
        source.sendSuccess(() -> Component.literal("--- tally ---"), false);
        tally.forEach((k, v) -> source.sendSuccess(() -> Component.literal("  " + k + "  x" + v), false));
        int total = n;
        source.sendSuccess(() -> Component.literal(total + " cells."), false);
        return total;
    }

    private static int audit(CommandSourceStack source, int mode) {
        if (mode == 1) {
            dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinFeature.startAudit();
            source.sendSuccess(() -> Component.literal("ore vein placement audit cleared and recording"), false);
            return 1;
        }
        if (mode == 2) {
            dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinFeature.stopAudit();
            source.sendSuccess(() -> Component.literal("ore vein placement audit stopped"), false);
            return 1;
        }
        if (!dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinFeature.auditing()) {
            source.sendSuccess(
                    () -> Component.literal(
                            "audit is off; run '/continuum2 worldgen audit reset' first, then generate chunks"),
                    false);
            return 0;
        }
        java.util.Map<String, Long> snap =
                dev.ftb.mods.ftbcontinuum2companion.worldgen.orevein.OreVeinFeature.auditSnapshot();
        java.util.Map<String, long[]> rolled = new java.util.TreeMap<>();
        for (java.util.Map.Entry<String, Long> e : snap.entrySet()) {
            String[] parts = e.getKey().split("	");
            String rowKey = parts[0] + "	" + parts[1];
            int y = Integer.parseInt(parts[2].substring(2));
            long[] row = rolled.computeIfAbsent(rowKey, k -> new long[] {0, Integer.MAX_VALUE, Integer.MIN_VALUE});
            row[0] += e.getValue();
            row[1] = Math.min(row[1], y);
            row[2] = Math.max(row[2], y);
        }
        source.sendSuccess(() -> Component.literal("ore vein placements (vein / block / count / minY / maxY):"), false);
        for (java.util.Map.Entry<String, long[]> e : rolled.entrySet()) {
            String line = "  " + e.getKey().replace("	", "  ") + "  " + e.getValue()[0] + "  " + e.getValue()[1] + "  "
                    + e.getValue()[2];
            source.sendSuccess(() -> Component.literal(line), false);
        }
        int n = rolled.size();
        source.sendSuccess(() -> Component.literal(n + " rows."), false);
        return n;
    }

    private static void describeInline(CommandSourceStack source, ServerLevel level, Holder<PlacedFeature> holder) {
        try {
            RegistryOps<JsonElement> ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            JsonElement json = PlacedFeature.DIRECT_CODEC
                    .encodeStart(ops, holder.value())
                    .resultOrPartial(
                            err -> source.sendSuccess(() -> Component.literal("      encode failed: " + err), false))
                    .orElse(null);
            if (json == null) {
                return;
            }
            String text = json.toString();
            Set<String> states = new LinkedHashSet<>();
            Matcher m = Pattern.compile("\"Name\"\s*:\s*\"([^\"]+)\"").matcher(text);
            while (m.find()) {
                states.add(m.group(1));
            }
            if (!states.isEmpty()) {
                source.sendSuccess(() -> Component.literal("      places: " + String.join(", ", states)), false);
            }
            for (int i = 0; i < text.length() && i < 4000; i += 400) {
                String chunk = text.substring(i, Math.min(text.length(), i + 400));
                source.sendSuccess(() -> Component.literal("      | " + chunk), false);
            }
        } catch (Exception e) {
            source.sendSuccess(() -> Component.literal("      inline dump failed: " + e), false);
        }
    }

    private static int features(CommandSourceStack source, String filter) {
        ServerLevel level = source.getLevel();
        BlockPos pos = BlockPos.containing(source.getPosition());
        Holder<Biome> biome = level.getBiome(pos);
        String biomeId = biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
        source.sendSuccess(
                () -> Component.translatable(
                        "commands.continuum2.worldgen.features_header",
                        biomeId,
                        level.dimension().location().toString()),
                false);

        List<HolderSet<PlacedFeature>> steps =
                biome.value().getGenerationSettings().features();
        GenerationStep.Decoration[] names = GenerationStep.Decoration.values();
        int shown = 0;
        for (int i = 0; i < steps.size(); i++) {
            String step = i < names.length ? names[i].getName() : Integer.toString(i);
            for (Holder<PlacedFeature> holder : steps.get(i)) {
                String id = holder.unwrapKey().map(k -> k.location().toString()).orElse("(inline)");
                if (!filter.isEmpty() && !id.contains(filter) && !step.contains(filter)) {
                    continue;
                }
                shown++;
                source.sendSuccess(
                        () -> Component.translatable("commands.continuum2.worldgen.feature_entry", step, id), false);
                if (!holder.unwrapKey().isPresent()) {
                    describeInline(source, level, holder);
                }
            }
        }
        int total = shown;
        source.sendSuccess(() -> Component.translatable("commands.continuum2.worldgen.features_total", total), false);
        return total;
    }

    private static final class Counts {
        long blocks;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        final Set<String> biomes = new LinkedHashSet<>();
        final Set<ChunkPos> chunks = new LinkedHashSet<>();
    }

    private static int scan(CommandSourceStack source, int radius) {
        ServerLevel level = source.getLevel();
        ResourceKey<Level> dimension = level.dimension();

        Registry<OreVeinDefinition> registry = level.registryAccess().registryOrThrow(OreVeins.REGISTRY_KEY);
        Map<String, Set<String>> expected = new TreeMap<>();
        for (Map.Entry<ResourceKey<OreVeinDefinition>, OreVeinDefinition> entry : registry.entrySet()) {
            OreVeinDefinition definition = entry.getValue();
            if (!definition.canGenerate() || !definition.isForDimension(dimension)) {
                continue;
            }
            for (Block block : blocksOf(definition)) {
                for (String variant : variantsOf(block)) {
                    expected.computeIfAbsent(variant, k -> new LinkedHashSet<>())
                            .add(entry.getKey().location().getPath());
                }
            }
        }
        if (expected.isEmpty()) {
            source.sendFailure(Component.translatable(
                    "commands.continuum2.worldgen.no_veins",
                    dimension.location().toString()));
            return 0;
        }

        Set<Block> targets = new LinkedHashSet<>();
        for (String blockId : expected.keySet()) {
            BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(blockId)).ifPresent(targets::add);
        }

        ChunkPos origin = new ChunkPos(BlockPos.containing(source.getPosition()));
        int side = radius * 2 + 1;
        source.sendSuccess(
                () -> Component.translatable(
                        "commands.continuum2.worldgen.scanning",
                        side * side,
                        dimension.location().toString()),
                false);

        Map<String, Counts> found = new TreeMap<>();
        Map<Integer, Map<String, Long>> strata = new TreeMap<>();
        int scanned = 0;
        for (int cx = origin.x - radius; cx <= origin.x + radius; cx++) {
            for (int cz = origin.z - radius; cz <= origin.z + radius; cz++) {
                ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, true);
                if (chunk == null) {
                    continue;
                }
                scanned++;
                ChunkPos pos = new ChunkPos(cx, cz);
                LevelChunkSection[] sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    LevelChunkSection section = sections[i];
                    if (section == null || section.hasOnlyAir()) {
                        continue;
                    }
                    int sectionMinY = chunk.getMinBuildHeight() + i * 16;
                    Map<String, Long> band = strata.computeIfAbsent(sectionMinY, k -> new TreeMap<>());
                    section.getStates().count((state, count) -> {
                        if (!state.isAir()) {
                            band.merge(id(state.getBlock()), (long) count, Long::sum);
                        }
                        if (!targets.contains(state.getBlock())) {
                            return;
                        }
                        Counts c = found.computeIfAbsent(id(state.getBlock()), k -> new Counts());
                        c.blocks += count;
                        c.minY = Math.min(c.minY, sectionMinY);
                        c.maxY = Math.max(c.maxY, sectionMinY + 15);
                        c.chunks.add(pos);
                    });
                }
                if (!found.isEmpty()) {
                    Holder<Biome> biome = level.getBiome(
                            pos.getMiddleBlockPosition(chunk.getHeight(Heightmap.Types.WORLD_SURFACE, 8, 8)));
                    String biomeId =
                            biome.unwrapKey().map(k -> k.location().toString()).orElse("?");
                    for (Counts c : found.values()) {
                        if (c.chunks.contains(pos)) {
                            c.biomes.add(biomeId);
                        }
                    }
                }
            }
        }

        List<String> missing = new ArrayList<>();
        for (String blockId : expected.keySet()) {
            if (!found.containsKey(blockId)) {
                missing.add(blockId);
            }
        }

        int chunksScanned = scanned;
        source.sendSuccess(
                () -> Component.translatable(
                        "commands.continuum2.worldgen.summary",
                        chunksScanned,
                        found.size(),
                        expected.size(),
                        missing.size()),
                false);

        List<Map.Entry<String, Counts>> ordered = new ArrayList<>(found.entrySet());
        ordered.sort(Comparator.<Map.Entry<String, Counts>>comparingLong(e -> -e.getValue().blocks));
        int shown = 0;
        for (Map.Entry<String, Counts> entry : ordered) {
            if (shown++ >= CHAT_SAMPLE) {
                int more = ordered.size() - CHAT_SAMPLE;
                source.sendSuccess(() -> Component.translatable("commands.continuum2.worldgen.more", more), false);
                break;
            }
            Counts c = entry.getValue();
            source.sendSuccess(
                    () -> Component.translatable(
                            "commands.continuum2.worldgen.entry",
                            entry.getKey(),
                            c.blocks,
                            c.chunks.size(),
                            c.minY,
                            c.maxY),
                    false);
        }
        for (String blockId : missing) {
            source.sendSuccess(
                    () -> Component.translatable(
                            "commands.continuum2.worldgen.missing", blockId, String.join(", ", expected.get(blockId))),
                    false);
        }

        for (Map.Entry<Integer, Map<String, Long>> band : strata.entrySet()) {
            String top = band.getValue().entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                    .limit(2)
                    .map(e -> e.getKey() + " " + e.getValue())
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("empty");
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.worldgen.strata", band.getKey(), top), false);
        }

        Path file = source.getServer().getServerDirectory().resolve(FILE_NAME);
        CommandIo.writeTsv(source, file, out -> {
            out.write("# dimension\t" + dimension.location() + "\n");
            out.write("# chunks\t" + chunksScanned + "\n");
            out.write("block\tveins\tblocks\tchunks\tmin_y\tmax_y\tbiomes\n");
            int rows = 0;
            for (Map.Entry<String, Counts> entry : ordered) {
                Counts c = entry.getValue();
                out.write(String.join(
                                "\t",
                                entry.getKey(),
                                String.join(",", expected.getOrDefault(entry.getKey(), Set.of())),
                                Long.toString(c.blocks),
                                Integer.toString(c.chunks.size()),
                                Integer.toString(c.minY),
                                Integer.toString(c.maxY),
                                String.join(",", c.biomes))
                        + "\n");
                rows++;
            }
            for (String blockId : missing) {
                out.write(String.join("\t", blockId, String.join(",", expected.get(blockId)), "0", "0", "", "", "")
                        + "\n");
                rows++;
            }
            return rows;
        });
        source.sendSuccess(() -> Component.translatable("commands.continuum2.worldgen.wrote", FILE_NAME), false);
        return found.size();
    }

    private static Set<Block> blocksOf(OreVeinDefinition definition) {
        Set<Block> blocks = new LinkedHashSet<>();
        collect(definition.generator(), blocks);
        return blocks;
    }

    private static void collect(Object node, Set<Block> out) {
        if (node instanceof Block block) {
            out.add(block);
            return;
        }
        if (node instanceof Iterable<?> items) {
            for (Object item : items) {
                collect(item, out);
            }
            return;
        }
        if (node instanceof Record record) {
            for (var component : record.getClass().getRecordComponents()) {
                try {
                    collect(component.getAccessor().invoke(record), out);
                } catch (ReflectiveOperationException ignored) {
                }
            }
        }
    }

    private static Set<String> variantsOf(Block block) {
        Set<String> out = new LinkedHashSet<>();
        ResourceLocation base = BuiltInRegistries.BLOCK.getKey(block);
        out.add(base.toString());
        String path = base.getPath();
        ResourceLocation other = path.startsWith("deepslate_")
                ? base.withPath(path.substring("deepslate_".length()))
                : base.withPath("deepslate_" + path);
        if (BuiltInRegistries.BLOCK.containsKey(other)) {
            out.add(other.toString());
        }
        return out;
    }

    private static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
