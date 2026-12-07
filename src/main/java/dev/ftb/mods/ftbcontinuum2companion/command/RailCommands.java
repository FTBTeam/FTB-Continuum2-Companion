package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.Curve;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.Inspection;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.Site;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRailSites.State;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.Kind;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRails.RailCell;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityRoadStubs;
import dev.ftb.mods.ftbcontinuum2companion.compat.lostcities.LostCityTrackLinker;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

final class RailCommands {
    private static final int MAX_RADIUS = 64;
    private static final int CHAT_ROWS = 33;
    private static final String FILE_NAME = "continuum2_rails_map.tsv";
    private static final String SITES_FILE_NAME = "continuum2_rails_sites.tsv";
    private static final String STREETS_FILE_NAME = "continuum2_streets_map.tsv";
    private static final int CHAT_SITES = 40;

    private RailCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("rails")
                .then(Commands.literal("map")
                        .then(Commands.argument("chunk_radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                .executes(ctx -> map(
                                        ctx.getSource(),
                                        BlockPos.containing(ctx.getSource().getPosition()),
                                        IntegerArgumentType.getInteger(ctx, "chunk_radius")))
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> map(
                                                        ctx.getSource(),
                                                        new BlockPos(
                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                0,
                                                                IntegerArgumentType.getInteger(ctx, "z")),
                                                        IntegerArgumentType.getInteger(ctx, "chunk_radius")))))))
                .then(Commands.literal("streets")
                        .then(Commands.argument("chunk_radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> streets(
                                                        ctx.getSource(),
                                                        new BlockPos(
                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                0,
                                                                IntegerArgumentType.getInteger(ctx, "z")),
                                                        IntegerArgumentType.getInteger(ctx, "chunk_radius")))))))
                .then(Commands.literal("sites")
                        .then(Commands.argument("chunk_radius", IntegerArgumentType.integer(0, MAX_RADIUS))
                                .executes(ctx -> sites(
                                        ctx.getSource(),
                                        BlockPos.containing(ctx.getSource().getPosition()),
                                        IntegerArgumentType.getInteger(ctx, "chunk_radius")))
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                .executes(ctx -> sites(
                                                        ctx.getSource(),
                                                        new BlockPos(
                                                                IntegerArgumentType.getInteger(ctx, "x"),
                                                                0,
                                                                IntegerArgumentType.getInteger(ctx, "z")),
                                                        IntegerArgumentType.getInteger(ctx, "chunk_radius")))))));
        if (ModList.get().isLoaded("create")) {
            root.then(Commands.literal("graph").executes(ctx -> LostCityTrackLinker.describe(ctx.getSource())));
        }
        return root;
    }

    private static int map(CommandSourceStack source, BlockPos centre, int radius) {
        ServerLevel level = source.getLevel();
        if (!LostCityRails.available() || !LostCityRails.isLostCityLevel(level)) {
            source.sendFailure(Component.literal(
                    "No Lost Cities rail layout in " + level.dimension().location()));
            return 0;
        }
        int cx = centre.getX() >> 4;
        int cz = centre.getZ() >> 4;
        Map<Kind, Integer> counts = new EnumMap<>(Kind.class);
        StringBuilder[] rows = new StringBuilder[radius * 2 + 1];
        Path file = source.getServer().getServerDirectory().resolve(FILE_NAME);
        int written = CommandIo.writeTsv(source, file, out -> {
            out.write("chunk_x\tchunk_z\ttype\tlevel\ty\tdirection\tclosed\n");
            int lines = 0;
            for (int dz = -radius; dz <= radius; dz++) {
                StringBuilder row = new StringBuilder();
                for (int dx = -radius; dx <= radius; dx++) {
                    Optional<RailCell> cell = LostCityRails.cell(level, cx + dx, cz + dz);
                    if (cell.isEmpty()) {
                        row.append('.');
                        continue;
                    }
                    RailCell c = cell.get();
                    row.append(c.kind().symbol());
                    counts.merge(c.kind(), 1, Integer::sum);
                    out.write(c.chunkX() + "\t" + c.chunkZ() + "\t" + c.kind().name() + "\t" + c.level() + "\t" + c.y()
                            + "\t" + c.direction() + "\t" + LostCityRails.closedSides(level, c) + "\n");
                    lines++;
                }
                rows[dz + radius] = row;
            }
            return lines;
        });
        if (written < 0) {
            return 0;
        }
        if (rows.length <= CHAT_ROWS) {
            for (StringBuilder row : rows) {
                String text = row.toString();
                source.sendSuccess(() -> Component.literal(text), false);
            }
        }
        StringBuilder summary = new StringBuilder();
        counts.forEach(
                (kind, n) -> summary.append(kind.name()).append(' ').append(n).append("  "));
        String text = written + " rail chunk(s) around chunk " + cx + "," + cz + ": "
                + summary.toString().trim() + " (" + file.getFileName() + ")";
        source.sendSuccess(() -> Component.literal(text), false);
        return written;
    }

    private static int streets(CommandSourceStack source, BlockPos centre, int radius) {
        ServerLevel level = source.getLevel();
        if (!LostCityRails.available() || !LostCityRails.isLostCityLevel(level)) {
            source.sendFailure(
                    Component.literal("No Lost Cities in " + level.dimension().location()));
            return 0;
        }
        Path file = source.getServer().getServerDirectory().resolve(STREETS_FILE_NAME);
        int written = CommandIo.writeTsv(
                source,
                file,
                out -> LostCityRoadStubs.writeStreets(level, centre.getX() >> 4, centre.getZ() >> 4, radius, out));
        if (written < 0) {
            return 0;
        }
        String text = written + " chunk(s) written to " + file.getFileName();
        source.sendSuccess(() -> Component.literal(text), false);
        return written;
    }

    private static int sites(CommandSourceStack source, BlockPos centre, int radius) {
        ServerLevel level = source.getLevel();
        if (!LostCityRails.available() || !LostCityRails.isLostCityLevel(level)) {
            source.sendFailure(Component.literal(
                    "No Lost Cities rail layout in " + level.dimension().location()));
            return 0;
        }
        int cx = centre.getX() >> 4;
        int cz = centre.getZ() >> 4;
        List<String> lines = new ArrayList<>();
        Map<State, Integer> states = new EnumMap<>(State.class);
        int[] siteCount = {0, 0};
        Path file = source.getServer().getServerDirectory().resolve(SITES_FILE_NAME);
        int written = CommandIo.writeTsv(source, file, out -> {
            out.write("chunk_x\tchunk_z\ttype\tdirection\tcurve\tfrom\tfrom_shape\tto\tto_shape"
                    + "\tstart_from\tstart_to\taxis_from\taxis_to\treplaced\tstate\tdetail\n");
            int rows = 0;
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    Optional<Site> planned = LostCityRailSites.plan(level, cx + dx, cz + dz);
                    if (planned.isEmpty()) {
                        continue;
                    }
                    Site site = planned.get();
                    RailCell c = site.cell();
                    siteCount[0]++;
                    siteCount[1] += site.curves().size();
                    Map<State, Integer> here = new EnumMap<>(State.class);
                    String firstDetail = "";
                    for (Curve curve : site.curves()) {
                        Inspection inspection = LostCityRailSites.inspect(level, curve);
                        here.merge(inspection.state(), 1, Integer::sum);
                        states.merge(inspection.state(), 1, Integer::sum);
                        if (firstDetail.isEmpty() && inspection.state() == State.MISMATCH) {
                            firstDetail = curve.label() + ": " + inspection.detail();
                        }
                        out.write(c.chunkX() + "\t" + c.chunkZ() + "\t"
                                + c.kind().name() + "\t" + c.direction()
                                + "\t" + curve.label()
                                + "\t"
                                + LostCityRailSites.shortPos(curve.first().anchor())
                                + "\t" + curve.first().shape()
                                + "\t"
                                + LostCityRailSites.shortPos(curve.second().anchor())
                                + "\t" + curve.second().shape()
                                + "\t" + curve.first().start() + "\t"
                                + curve.second().start()
                                + "\t" + curve.first().axis() + "\t"
                                + curve.second().axis()
                                + "\t" + curve.removed().size()
                                + "\t" + inspection.state() + "\t" + inspection.detail() + "\n");
                        rows++;
                    }
                    StringBuilder line = new StringBuilder()
                            .append(c.chunkX())
                            .append(',')
                            .append(c.chunkZ())
                            .append(' ')
                            .append(c.kind().symbol())
                            .append(' ')
                            .append(c.direction())
                            .append(": ")
                            .append(site.curves().size())
                            .append(" curve(s)");
                    here.forEach((state, n) -> line.append(' ')
                            .append(state.name().toLowerCase())
                            .append(' ')
                            .append(n));
                    if (!firstDetail.isEmpty()) {
                        line.append(" (").append(firstDetail).append(')');
                    }
                    for (String skip : site.skipped()) {
                        line.append("; skipped ").append(skip);
                    }
                    lines.add(line.toString());
                }
            }
            return rows;
        });
        if (written < 0) {
            return 0;
        }
        lines.stream().limit(CHAT_SITES).forEach(text -> source.sendSuccess(() -> Component.literal(text), false));
        StringBuilder summary = new StringBuilder();
        states.forEach((state, n) ->
                summary.append(state.name().toLowerCase()).append(' ').append(n).append("  "));
        String text = siteCount[0] + " site(s), " + siteCount[1] + " curve(s) around chunk " + cx + "," + cz + ": "
                + summary.toString().trim() + " (" + file.getFileName() + ")";
        source.sendSuccess(() -> Component.literal(text), false);
        return siteCount[0];
    }
}
