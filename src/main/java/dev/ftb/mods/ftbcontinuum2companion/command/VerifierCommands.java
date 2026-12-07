package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbcontinuum2companion.verifier.EraDelivery;
import dev.ftb.mods.ftbcontinuum2companion.verifier.GraphRecipe;
import dev.ftb.mods.ftbcontinuum2companion.verifier.NautecBacteria;
import dev.ftb.mods.ftbcontinuum2companion.verifier.Node;
import dev.ftb.mods.ftbcontinuum2companion.verifier.RecipeGraph;
import dev.ftb.mods.ftbcontinuum2companion.verifier.RecipeGraphCache;
import dev.ftb.mods.ftbcontinuum2companion.verifier.RecipeTreeVerifier;
import dev.ftb.mods.ftbcontinuum2companion.verifier.SeedSet;
import dev.ftb.mods.ftbcontinuum2companion.verifier.VerifierSeeds;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class VerifierCommands {
    private static final int CHAT_SAMPLE = 8;

    private VerifierCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("verify")
                .then(Commands.literal("seeds").executes(ctx -> seeds(ctx.getSource())))
                .then(Commands.literal("why")
                        .executes(ctx -> why(ctx.getSource()))
                        .then(Commands.literal("fluid")
                                .then(Commands.argument("fluid", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                                                BuiltInRegistries.FLUID.keySet(), builder))
                                        .then(Commands.argument("era", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        TimeVaultEras.all().stream()
                                                                .map(Era::id)
                                                                .toList(),
                                                        builder))
                                                .executes(ctx -> whyNode(
                                                        ctx.getSource(),
                                                        Node.fluid(ResourceLocationArgument.getId(ctx, "fluid")),
                                                        StringArgumentType.getString(ctx, "era"))))))
                        .then(Commands.literal("bacteria")
                                .then(Commands.argument("strain", ResourceLocationArgument.id())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                                                NautecBacteria.strainIds(
                                                        ctx.getSource().getServer()),
                                                builder))
                                        .then(Commands.argument("era", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        TimeVaultEras.all().stream()
                                                                .map(Era::id)
                                                                .toList(),
                                                        builder))
                                                .executes(ctx -> whyNode(
                                                        ctx.getSource(),
                                                        Node.bacteria(ResourceLocationArgument.getId(ctx, "strain")),
                                                        StringArgumentType.getString(ctx, "era"))))))
                        .then(Commands.literal("particle")
                                .then(Commands.argument("species", ResourceLocationArgument.id())
                                        .then(Commands.argument("era", StringArgumentType.word())
                                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                        TimeVaultEras.all().stream()
                                                                .map(Era::id)
                                                                .toList(),
                                                        builder))
                                                .executes(ctx -> whyNode(
                                                        ctx.getSource(),
                                                        Node.particle(ResourceLocationArgument.getId(ctx, "species")),
                                                        StringArgumentType.getString(ctx, "era"))))))
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(
                                        BuiltInRegistries.ITEM.keySet(), builder))
                                .executes(ctx ->
                                        whyItem(ctx.getSource(), ResourceLocationArgument.getId(ctx, "item"), null))
                                .then(Commands.argument("era", StringArgumentType.word())
                                        .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                                TimeVaultEras.all().stream()
                                                        .map(Era::id)
                                                        .toList(),
                                                builder))
                                        .executes(ctx -> whyItem(
                                                ctx.getSource(),
                                                ResourceLocationArgument.getId(ctx, "item"),
                                                StringArgumentType.getString(ctx, "era"))))))
                .then(Commands.literal("all").executes(ctx -> all(ctx.getSource())))
                .then(Commands.literal("run")
                        .then(Commands.argument("era", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        TimeVaultEras.all().stream()
                                                .map(Era::id)
                                                .toList(),
                                        builder))
                                .executes(ctx -> run(ctx.getSource(), StringArgumentType.getString(ctx, "era"), false))
                                .then(Commands.literal("peaceful")
                                        .executes(ctx -> run(
                                                ctx.getSource(), StringArgumentType.getString(ctx, "era"), true)))));
    }

    private static int seeds(CommandSourceStack source) {
        Map<String, SeedSet> all = VerifierSeeds.all();
        if (all.isEmpty()) {
            source.sendFailure(
                    Component.translatable("commands.continuum2.verify.no_seed_sets", VerifierSeeds.DIRECTORY));
            return 0;
        }
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.seeds_header")
                        .withStyle(ChatFormatting.AQUA),
                false);
        for (Era era : TimeVaultEras.all()) {
            SeedSet set = all.get(era.id());
            if (set == null) {
                source.sendSuccess(
                        () -> Component.translatable("commands.continuum2.verify.seeds_none", era.id())
                                .withStyle(ChatFormatting.GOLD),
                        false);
            } else {
                source.sendSuccess(
                        () -> Component.translatable(
                                        "commands.continuum2.verify.seeds_entry",
                                        era.id(),
                                        set.size(),
                                        set.hostileSize())
                                .withStyle(ChatFormatting.GRAY),
                        false);
            }
        }
        return all.size();
    }

    private static int run(CommandSourceStack source, String era, boolean peaceful) {
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.building")
                        .withStyle(ChatFormatting.GRAY),
                false);

        List<String> missingSeedEras = new ArrayList<>();
        Set<Node> seedNodes = VerifierSeeds.resolve(era, peaceful, missingSeedEras);
        if (seedNodes.isEmpty()) {
            source.sendFailure(Component.translatable("commands.continuum2.verify.no_seeds", era));
            return 0;
        }

        RecipeGraph graph = RecipeGraphCache.get(source.getServer());
        Set<Node> seeds = EraDelivery.withDeliveries(graph, seedNodes, era, peaceful);
        RecipeTreeVerifier.Report report = RecipeTreeVerifier.run(
                graph,
                seeds,
                era,
                peaceful,
                missingSeedEras,
                recipe -> true,
                EraDelivery.vaultArrivals(graph, era, peaceful));
        Set<Node> vault = report.vaulted();

        java.nio.file.Path file = reportPath(source, era, peaceful);
        if (CommandIo.writeTsv(source, file, out -> write(graph, report, vault, out)) < 0) {
            return 0;
        }

        source.sendSuccess(
                () -> Component.translatable(
                                peaceful
                                        ? "commands.continuum2.verify.header_peaceful"
                                        : "commands.continuum2.verify.header",
                                era)
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                true);
        source.sendSuccess(
                () -> Component.translatable(
                                "commands.continuum2.verify.summary",
                                report.seedCount(),
                                report.readableRecipes(),
                                report.recipeCount(),
                                report.usableRecipes(),
                                report.passes())
                        .withStyle(ChatFormatting.GRAY),
                false);
        source.sendSuccess(
                () -> Component.translatable(
                                "commands.continuum2.verify.reachable",
                                report.reachable().size())
                        .withStyle(ChatFormatting.GRAY),
                false);

        ChatFormatting blockedColour = report.blockedCount() == 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.blocked", report.blockedCount())
                        .withStyle(blockedColour),
                false);
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.unseeded", report.unseededCount())
                        .withStyle(ChatFormatting.GRAY),
                false);

        if (!report.missingSeedEras().isEmpty()) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.verify.missing_seed_eras",
                                    String.join(", ", report.missingSeedEras()))
                            .withStyle(ChatFormatting.GOLD),
                    false);
        }
        if (graph.unreadable() > 0) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.verify.unreadable",
                                    graph.unreadable(),
                                    graph.unreadableByType().size())
                            .withStyle(ChatFormatting.GOLD),
                    false);
        }

        int shown = 0;
        for (RecipeTreeVerifier.Blocked entry : report.blocked()) {
            if (shown++ >= CHAT_SAMPLE) {
                break;
            }
            String missing = entry.missingGroups().isEmpty()
                    ? "?"
                    : RecipeTreeVerifier.describe(entry.missingGroups().get(0));
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.verify.blocked_entry",
                                    entry.node().toString(),
                                    missing)
                            .withStyle(ChatFormatting.RED),
                    false);
        }
        if (report.blockedCount() > CHAT_SAMPLE) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.verify.more_in_report", report.blockedCount() - CHAT_SAMPLE)
                            .withStyle(ChatFormatting.GRAY),
                    false);
        }

        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.wrote", file.toString())
                        .withStyle(ChatFormatting.GREEN),
                false);
        return report.blockedCount() == 0 ? 1 : 0;
    }

    private static java.nio.file.Path reportPath(CommandSourceStack source, String era, boolean peaceful) {
        return source.getServer()
                .getServerDirectory()
                .resolve("continuum2_verify_" + era + (peaceful ? "_peaceful" : "") + ".tsv");
    }

    private static int all(CommandSourceStack source) {
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.building")
                        .withStyle(ChatFormatting.GRAY),
                false);

        RecipeGraph graph = RecipeGraphCache.get(source.getServer());
        List<String> log = new ArrayList<>();
        int failed = 0;
        int written = 0;

        for (Era era : TimeVaultEras.all()) {
            for (boolean peaceful : new boolean[] {false, true}) {
                List<String> missingSeedEras = new ArrayList<>();
                Set<Node> seedNodes = VerifierSeeds.resolve(era.id(), peaceful, missingSeedEras);
                if (seedNodes.isEmpty()) {
                    source.sendFailure(Component.translatable("commands.continuum2.verify.no_seeds", era.id()));
                    failed++;
                    continue;
                }

                Set<Node> seeds = EraDelivery.withDeliveries(graph, seedNodes, era.id(), peaceful);
                Map<Node, Integer> arrivals = EraDelivery.vaultArrivals(graph, era.id(), peaceful);
                RecipeTreeVerifier.Report report = RecipeTreeVerifier.run(
                        graph, seeds, era.id(), peaceful, missingSeedEras, recipe -> true, arrivals);
                Set<Node> vault = report.vaulted();
                java.nio.file.Path file = reportPath(source, era.id(), peaceful);
                if (CommandIo.writeTsv(source, file, out -> write(graph, report, vault, out)) < 0) {
                    failed++;
                    continue;
                }

                String label = era.id() + (peaceful ? " (peaceful)" : "");
                String line = String.format(
                        "%-24s seeds %-5d reachable %-6d blocked %-5d unseeded %-5d ignored %d",
                        label,
                        report.seedCount(),
                        report.reachable().size(),
                        report.blockedCount(),
                        report.unseededCount(),
                        report.ignoredCount());
                log.add(line);
                if (!vault.isEmpty()) {
                    log.add("  " + vault.size() + " item(s) reachable only through the Time Vault from "
                            + EraDelivery.sourceEra(era.id()).orElse("?"));
                }
                if (!graph.strains().isEmpty()) {
                    log.add("  bacteria strains reachable " + reachableStrains(graph, report) + " of "
                            + graph.strains().size());
                    RecipeTreeVerifier.Report without = RecipeTreeVerifier.run(
                            graph,
                            seeds,
                            era.id(),
                            peaceful,
                            new ArrayList<>(),
                            recipe -> !NautecBacteria.isProduction(recipe.type()),
                            arrivals);
                    log.addAll(bacteriaGain(report, without));
                }
                log.add("  wrote " + file);
                written++;
                source.sendSuccess(
                        () -> Component.translatable(
                                        "commands.continuum2.verify.all_entry",
                                        label,
                                        report.reachable().size(),
                                        report.blockedCount(),
                                        report.unseededCount())
                                .withStyle(report.blockedCount() == 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                        false);
            }
        }

        if (graph.unreadable() > 0) {
            log.add(String.format(
                    "unreadable recipes: %d across %d types (%d more are expected and ignored)",
                    graph.unreadable(), graph.unreadableByType().size(), graph.expectedUnreadable()));
            graph.unreadableByType().forEach((type, n) -> log.add("  " + type + "	" + n));
        }
        DebugLog.append(source.getServer(), "verify all", log);

        int reports = written;
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.all_done", reports, DebugLog.FILE_NAME)
                        .withStyle(ChatFormatting.GREEN),
                true);
        return failed == 0 ? 1 : 0;
    }

    private static List<String> whyLog = null;

    private static int flushWhy(CommandSourceStack source, int result) {
        List<String> lines = whyLog;
        whyLog = null;
        if (lines != null && !lines.isEmpty()) {
            DebugLog.append(source.getServer(), "verify why", lines);
        }
        return result;
    }

    private static void say(CommandSourceStack source, String text, ChatFormatting style) {
        if (whyLog != null) {
            whyLog.add(text);
        }
        source.sendSuccess(
                () -> Component.literal(text)
                        .withStyle(st -> st.withColor(style)
                                .withClickEvent(new net.minecraft.network.chat.ClickEvent(
                                        net.minecraft.network.chat.ClickEvent.Action.COPY_TO_CLIPBOARD, text))
                                .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                        net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                        Component.literal("Click to copy")))),
                false);
    }

    private static int whyItem(CommandSourceStack source, ResourceLocation id, @javax.annotation.Nullable String era) {
        Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
        if (item == null) {
            source.sendFailure(Component.literal("unknown item " + id));
            return flushWhy(source, 0);
        }
        Node node = Node.of(item);
        if (era == null) {
            return describeProducers(source, node);
        }
        return whyNode(source, node, era);
    }

    private static int whyNode(CommandSourceStack source, Node node, String era) {
        whyLog = new ArrayList<>();
        Set<Node> seedNodes = VerifierSeeds.resolve(era, false, new ArrayList<>());
        if (seedNodes.isEmpty()) {
            source.sendFailure(Component.translatable("commands.continuum2.verify.no_seeds", era));
            return flushWhy(source, 0);
        }
        RecipeGraph graph = RecipeGraphCache.get(source.getServer());
        Set<Node> seeds = EraDelivery.withDeliveries(graph, seedNodes, era, false);
        RecipeTreeVerifier.Report report = RecipeTreeVerifier.run(
                graph,
                seeds,
                era,
                false,
                new ArrayList<>(),
                recipe -> true,
                EraDelivery.vaultArrivals(graph, era, false));
        if (report.vaulted().contains(node)) {
            say(
                    source,
                    node + ": not craftable in " + era + "; made in "
                            + EraDelivery.sourceEra(era).orElse("?") + " and returned through the Time Vault",
                    ChatFormatting.AQUA);
            return flushWhy(source, 0);
        }
        Set<Node> reachable = report.reachable();
        Map<Node, Integer> firstPass = report.firstPass();
        List<GraphRecipe> producers = RecipeTreeVerifier.producersOf(graph, node);

        if (!reachable.contains(node)) {
            say(
                    source,
                    node + ": not reachable in " + era + " (" + producers.size() + " producers, none satisfiable)",
                    ChatFormatting.AQUA);
            List<GraphRecipe> closest = producers.stream()
                    .sorted(java.util.Comparator.comparingInt(r ->
                            RecipeTreeVerifier.unsatisfiedGroups(r, reachable).size()))
                    .limit(CHAT_SAMPLE)
                    .toList();
            for (GraphRecipe recipe : closest) {
                List<Set<Node>> missing = RecipeTreeVerifier.unsatisfiedGroups(recipe, reachable);
                say(source, "  " + recipe.id() + "  [" + recipe.type() + "]", ChatFormatting.YELLOW);
                for (Set<Node> group : missing) {
                    say(source, "      missing " + labelled(graph, recipe, group), ChatFormatting.DARK_GRAY);
                }
            }
            if (producers.size() > CHAT_SAMPLE) {
                say(source, "  ... " + (producers.size() - CHAT_SAMPLE) + " more", ChatFormatting.GRAY);
            }
            return flushWhy(source, 0);
        }
        Integer pass = firstPass.get(node);
        if (pass == null || pass == 0) {
            say(source, node + ": seeded in " + era + ", no recipe needed", ChatFormatting.AQUA);
            return flushWhy(source, 0);
        }
        List<GraphRecipe> live = producers.stream()
                .filter(r -> r.satisfiedBy(reachable))
                .filter(r -> r.inputs().stream()
                        .allMatch(group ->
                                group.stream().anyMatch(in -> firstPass.getOrDefault(in, Integer.MAX_VALUE) < pass)))
                .toList();
        say(
                source,
                node + ": first reachable on pass " + pass + " in " + era + "; " + live.size() + " of "
                        + producers.size() + " producers unlocked it",
                ChatFormatting.AQUA);
        if (live.isEmpty()) {
            say(source, "  no producer unlocked it, which should not happen", ChatFormatting.GRAY);
            return flushWhy(source, 0);
        }
        for (GraphRecipe recipe : live) {
            say(source, "  " + recipe.id() + "  [" + recipe.type() + "]", ChatFormatting.GREEN);
            for (Set<Node> group : recipe.inputs()) {
                say(source, "      needs " + labelled(graph, recipe, group), ChatFormatting.DARK_GRAY);
            }
        }
        for (GraphRecipe recipe : producers) {
            if (live.contains(recipe)) {
                continue;
            }
            List<Set<Node>> missing = RecipeTreeVerifier.unsatisfiedGroups(recipe, reachable);
            if (missing.isEmpty()) {
                say(
                        source,
                        "  " + recipe.id() + "  [" + recipe.type() + "] also runs, from a later pass",
                        ChatFormatting.GRAY);
                continue;
            }
            say(source, "  " + recipe.id() + "  [" + recipe.type() + "] cannot run:", ChatFormatting.YELLOW);
            for (Set<Node> group : missing) {
                say(source, "      missing " + labelled(graph, recipe, group), ChatFormatting.DARK_GRAY);
            }
        }
        return flushWhy(source, live.size());
    }

    private static String labelled(RecipeGraph graph, GraphRecipe recipe, Set<Node> group) {
        String note = graph.conditionNote(recipe.id(), group);
        String described = RecipeTreeVerifier.describe(group);
        return note == null ? described : "process condition " + note + ": " + described;
    }

    private static int describeProducers(CommandSourceStack source, Node node) {
        RecipeGraph graph = RecipeGraphCache.get(source.getServer());
        List<GraphRecipe> producers = RecipeTreeVerifier.producersOf(graph, node);
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.producers", node.toString(), producers.size())
                        .withStyle(ChatFormatting.AQUA),
                false);
        if (producers.isEmpty()) {
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.verify.no_producers")
                            .withStyle(ChatFormatting.GRAY),
                    false);
            return 0;
        }
        int shown = 0;
        for (GraphRecipe recipe : producers) {
            if (shown++ >= CHAT_SAMPLE) {
                source.sendSuccess(
                        () -> Component.translatable("commands.continuum2.verify.more", producers.size() - CHAT_SAMPLE)
                                .withStyle(ChatFormatting.GRAY),
                        false);
                break;
            }
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.verify.producer_entry",
                                    recipe.id().toString(),
                                    recipe.type().toString())
                            .withStyle(ChatFormatting.GRAY),
                    false);
            for (Set<Node> group : recipe.inputs()) {
                source.sendSuccess(
                        () -> Component.translatable(
                                        "commands.continuum2.verify.producer_needs", RecipeTreeVerifier.describe(group))
                                .withStyle(ChatFormatting.DARK_GRAY),
                        false);
            }
        }
        return producers.size();
    }

    private static int why(CommandSourceStack source) throws CommandSyntaxException {
        Optional<ItemStack> held = CommandIo.heldItem(source, "commands.continuum2.verify.hold_item");
        if (held.isEmpty()) {
            return 0;
        }

        Node node = Node.of(held.get());
        RecipeGraph graph = RecipeGraphCache.get(source.getServer());
        List<GraphRecipe> producers = RecipeTreeVerifier.producersOf(graph, node);

        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.verify.producers", node.toString(), producers.size())
                        .withStyle(ChatFormatting.AQUA),
                false);
        if (producers.isEmpty()) {
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.verify.no_producers")
                            .withStyle(ChatFormatting.GRAY),
                    false);
            return 0;
        }

        int shown = 0;
        for (GraphRecipe recipe : producers) {
            if (shown++ >= CHAT_SAMPLE) {
                source.sendSuccess(
                        () -> Component.translatable("commands.continuum2.verify.more", producers.size() - CHAT_SAMPLE)
                                .withStyle(ChatFormatting.GRAY),
                        false);
                break;
            }
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.verify.producer_entry",
                                    recipe.id().toString(),
                                    recipe.type().toString())
                            .withStyle(ChatFormatting.GRAY),
                    false);
            for (Set<Node> group : recipe.inputs()) {
                source.sendSuccess(
                        () -> Component.translatable(
                                        "commands.continuum2.verify.producer_needs", RecipeTreeVerifier.describe(group))
                                .withStyle(ChatFormatting.DARK_GRAY),
                        false);
            }
        }
        return producers.size();
    }

    private static List<String> bacteriaGain(RecipeTreeVerifier.Report with, RecipeTreeVerifier.Report without) {
        List<String> only = new ArrayList<>();
        List<String> earlier = new ArrayList<>();
        for (Node node : with.reachable()) {
            if (node.kind() == Node.Kind.BACTERIA
                    || node.kind() == Node.Kind.PARTICLE
                    || node.id().getPath().startsWith("verifier/")) {
                continue;
            }
            if (!without.reachable().contains(node)) {
                only.add(node.toString());
                continue;
            }
            int now = with.firstPass().getOrDefault(node, 0);
            int before = without.firstPass().getOrDefault(node, 0);
            if (now < before) {
                earlier.add(node + " pass " + now + " instead of " + before);
            }
        }
        only.sort(null);
        earlier.sort(null);
        List<String> lines = new ArrayList<>();
        lines.add("  bacteria output: " + only.size() + " item(s) reachable only through a bio reactor, "
                + earlier.size() + " reached earlier through one");
        only.forEach(line -> lines.add("    only " + line));
        earlier.forEach(line -> lines.add("    earlier " + line));
        return lines;
    }

    private static long reachableStrains(RecipeGraph graph, RecipeTreeVerifier.Report report) {
        return graph.strains().stream().filter(report.reachable()::contains).count();
    }

    private static int write(
            RecipeGraph graph, RecipeTreeVerifier.Report report, Set<Node> vault, java.io.BufferedWriter out)
            throws java.io.IOException {
        out.write("# era\t" + report.era());
        out.newLine();
        out.write("# peaceful\t" + report.peaceful());
        out.newLine();
        out.write("# seeds\t" + report.seedCount());
        out.newLine();
        out.write("# recipes_total\t" + report.recipeCount());
        out.newLine();
        out.write("# recipes_readable\t" + report.readableRecipes());
        out.newLine();
        out.write("# recipes_usable\t" + report.usableRecipes());
        out.newLine();
        out.write("# reachable\t" + report.reachable().size());
        out.newLine();
        out.write("# blocked\t" + report.blockedCount());
        out.newLine();
        out.write("# unseeded\t" + report.unseededCount());
        out.newLine();
        out.write("# ignored\t" + report.ignoredCount());
        out.newLine();
        out.write("# vault\t" + vault.size());
        out.newLine();
        for (String era : report.missingSeedEras()) {
            out.write("# missing_seed_set\t" + era);
            out.newLine();
        }
        for (Map.Entry<String, Integer> entry : report.unreadableByType().entrySet()) {
            out.write("# unreadable_recipe_type\t" + entry.getKey() + "\t" + entry.getValue());
            out.newLine();
        }
        if (!graph.strains().isEmpty()) {
            out.write("# bacteria_reachable\t" + reachableStrains(graph, report) + "\t"
                    + graph.strains().size());
            out.newLine();
            for (Node strain : graph.strains()) {
                Integer pass = report.firstPass().get(strain);
                out.write("# bacteria\t" + strain + "\t"
                        + (report.reachable().contains(strain)
                                ? "REACHABLE\t" + (pass == null || pass == 0 ? "seed" : "pass " + pass)
                                : "BLOCKED\t"));
                out.newLine();
            }
        }

        out.write(
                "# one row per item registry entry; a node absent from this file does not exist rather than being reachable");
        out.newLine();
        out.write("status\tnode\trecipes\tclosest_recipe\tmissing");
        out.newLine();
        Set<Node> reported = new LinkedHashSet<>();
        for (RecipeTreeVerifier.Blocked entry : report.blocked()) {
            reported.add(entry.node());
            List<String> missing = entry.missingGroups().stream()
                    .map(RecipeTreeVerifier::describe)
                    .toList();
            out.write("BLOCKED\t" + entry.node() + "\t" + entry.recipeCount() + "\t"
                    + (entry.closestRecipe() == null ? "" : entry.closestRecipe()) + "\t"
                    + String.join(" | ", missing));
            out.newLine();
        }
        for (Node node : report.unseeded()) {
            reported.add(node);
            out.write("UNSEEDED\t" + node + "\t0\t\t");
            out.newLine();
        }
        for (Node node : report.reachable()) {
            if (node.kind() != Node.Kind.ITEM || !reported.add(node)) {
                continue;
            }
            if (vault.contains(node)) {
                out.write("VAULT\t" + node + "\t\t\tfrom "
                        + EraDelivery.sourceEra(report.era()).orElse("?"));
                out.newLine();
                continue;
            }
            Integer pass = report.firstPass().get(node);
            out.write("REACHABLE" + "\t" + node + "\t\t\t" + (pass == null ? "seed" : "pass " + pass));
            out.newLine();
        }
        for (Item ignoredItem : BuiltInRegistries.ITEM) {
            Node node = Node.of(ignoredItem);
            if (!reported.add(node)) {
                continue;
            }
            out.write("IGNORED" + "\t" + node + "\t\t\t");
            out.newLine();
        }
        return report.blockedCount() + report.unseededCount();
    }
}
