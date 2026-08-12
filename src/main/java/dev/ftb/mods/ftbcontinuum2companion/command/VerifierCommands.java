package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbcontinuum2companion.verifier.GraphRecipe;
import dev.ftb.mods.ftbcontinuum2companion.verifier.Node;
import dev.ftb.mods.ftbcontinuum2companion.verifier.RecipeGraph;
import dev.ftb.mods.ftbcontinuum2companion.verifier.RecipeTreeVerifier;
import dev.ftb.mods.ftbcontinuum2companion.verifier.SeedSet;
import dev.ftb.mods.ftbcontinuum2companion.verifier.VerifierSeeds;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

final class VerifierCommands {
    private static final int CHAT_SAMPLE = 8;

    private VerifierCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("verify")
            .then(Commands.literal("seeds").executes(ctx -> seeds(ctx.getSource())))
            .then(Commands.literal("why").executes(ctx -> why(ctx.getSource())))
            .then(Commands.literal("run")
                .then(Commands.argument("era", StringArgumentType.word())
                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                        TimeVaultEras.all().stream().map(Era::id).toList(), builder))
                    .executes(ctx -> run(ctx.getSource(), StringArgumentType.getString(ctx, "era"), false))
                    .then(Commands.literal("peaceful")
                        .executes(ctx -> run(ctx.getSource(), StringArgumentType.getString(ctx, "era"), true)))));
    }

    private static int seeds(CommandSourceStack source) {
        Map<String, SeedSet> all = VerifierSeeds.all();
        if (all.isEmpty()) {
            source.sendFailure(Component.literal("No seed sets loaded. Author them under data/<namespace>/"
                + VerifierSeeds.DIRECTORY + "/<era>.json"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Verifier seed sets:").withStyle(ChatFormatting.AQUA), false);
        for (Era era : TimeVaultEras.all()) {
            SeedSet set = all.get(era.id());
            if (set == null) {
                source.sendSuccess(() -> Component.literal("  " + era.id() + ": none")
                    .withStyle(ChatFormatting.GOLD), false);
            } else {
                source.sendSuccess(() -> Component.literal("  " + era.id() + ": " + set.size()
                    + " entries, " + set.hostileSize() + " hostile-only").withStyle(ChatFormatting.GRAY), false);
            }
        }
        return all.size();
    }

    private static int run(CommandSourceStack source, String era, boolean peaceful) {
        source.sendSuccess(() -> Component.literal("Building recipe graph, this can take a few seconds.")
            .withStyle(ChatFormatting.GRAY), false);

        List<String> missingSeedEras = new ArrayList<>();
        Set<Node> seedNodes = VerifierSeeds.resolve(era, peaceful, missingSeedEras);
        if (seedNodes.isEmpty()) {
            source.sendFailure(Component.literal("No seeds resolved for era '" + era
                + "'. Nothing is reachable without them, so the report would be meaningless."));
            return 0;
        }

        RecipeGraph graph = RecipeGraph.build(source.getServer());
        RecipeTreeVerifier.Report report = RecipeTreeVerifier.run(graph, seedNodes, era, peaceful, missingSeedEras);

        Path file = source.getServer().getServerDirectory()
            .resolve("continuum2_verify_" + era + (peaceful ? "_peaceful" : "") + ".tsv");
        try {
            write(report, file);
        } catch (IOException e) {
            source.sendFailure(Component.literal("Could not write " + file + ": " + e.getMessage()));
            return 0;
        }

        source.sendSuccess(() -> Component.literal("Verify " + era + (peaceful ? " (peaceful)" : ""))
            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
        source.sendSuccess(() -> Component.literal("  seeds " + report.seedCount()
            + ", recipes " + report.readableRecipes() + "/" + report.recipeCount() + " readable"
            + ", " + report.usableRecipes() + " usable in " + report.passes() + " passes")
            .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal("  reachable items and fluids: " + report.reachable().size())
            .withStyle(ChatFormatting.GRAY), false);

        ChatFormatting blockedColour = report.blockedCount() == 0 ? ChatFormatting.GREEN : ChatFormatting.RED;
        source.sendSuccess(() -> Component.literal("  blocked (has recipes, none satisfiable): "
            + report.blockedCount()).withStyle(blockedColour), false);
        source.sendSuccess(() -> Component.literal("  unseeded (no recipe at all): " + report.unseededCount()
            + ", these are worldgen, loot or creative-only unless a seed is missing")
            .withStyle(ChatFormatting.GRAY), false);

        if (!report.missingSeedEras().isEmpty()) {
            source.sendSuccess(() -> Component.literal("  no seed set for era(s): "
                + String.join(", ", report.missingSeedEras())).withStyle(ChatFormatting.GOLD), false);
        }
        if (graph.unreadable() > 0) {
            source.sendSuccess(() -> Component.literal("  unreadable recipes: " + graph.unreadable()
                + " across " + graph.unreadableByType().size() + " types, listed in the report")
                .withStyle(ChatFormatting.GOLD), false);
        }

        int shown = 0;
        for (RecipeTreeVerifier.Blocked entry : report.blocked()) {
            if (shown++ >= CHAT_SAMPLE) {
                break;
            }
            String missing = entry.missingGroups().isEmpty() ? "?"
                : RecipeTreeVerifier.describe(entry.missingGroups().get(0));
            source.sendSuccess(() -> Component.literal("    " + entry.node() + " needs " + missing)
                .withStyle(ChatFormatting.RED), false);
        }
        if (report.blockedCount() > CHAT_SAMPLE) {
            source.sendSuccess(() -> Component.literal("    ... " + (report.blockedCount() - CHAT_SAMPLE)
                + " more in the report").withStyle(ChatFormatting.GRAY), false);
        }

        source.sendSuccess(() -> Component.literal("  wrote " + file).withStyle(ChatFormatting.GREEN), false);
        return report.blockedCount() == 0 ? 1 : 0;
    }

    private static int why(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("Hold the item you want explained."));
            return 0;
        }

        Node node = Node.of(stack);
        RecipeGraph graph = RecipeGraph.build(source.getServer());
        List<GraphRecipe> producers = RecipeTreeVerifier.producersOf(graph, node);

        source.sendSuccess(() -> Component.literal(node + ": " + producers.size() + " recipe(s) produce it")
            .withStyle(ChatFormatting.AQUA), false);
        if (producers.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  Nothing crafts this. It has to come from worldgen, "
                + "loot or a mob drop, so it belongs in a seed set if players can get it in an era.")
                .withStyle(ChatFormatting.GRAY), false);
            return 0;
        }

        int shown = 0;
        for (GraphRecipe recipe : producers) {
            if (shown++ >= CHAT_SAMPLE) {
                source.sendSuccess(() -> Component.literal("  ... " + (producers.size() - CHAT_SAMPLE) + " more")
                    .withStyle(ChatFormatting.GRAY), false);
                break;
            }
            source.sendSuccess(() -> Component.literal("  " + recipe.id() + "  [" + recipe.type() + "]")
                .withStyle(ChatFormatting.GRAY), false);
            for (Set<Node> group : recipe.inputs()) {
                source.sendSuccess(() -> Component.literal("      needs " + RecipeTreeVerifier.describe(group))
                    .withStyle(ChatFormatting.DARK_GRAY), false);
            }
        }
        return producers.size();
    }

    private static void write(RecipeTreeVerifier.Report report, Path file) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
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
            for (String era : report.missingSeedEras()) {
                out.write("# missing_seed_set\t" + era);
                out.newLine();
            }
            for (Map.Entry<String, Integer> entry : report.unreadableByType().entrySet()) {
                out.write("# unreadable_recipe_type\t" + entry.getKey() + "\t" + entry.getValue());
                out.newLine();
            }

            out.write("status\tnode\trecipes\tclosest_recipe\tmissing");
            out.newLine();
            for (RecipeTreeVerifier.Blocked entry : report.blocked()) {
                List<String> missing = entry.missingGroups().stream()
                    .map(RecipeTreeVerifier::describe)
                    .toList();
                out.write("BLOCKED\t" + entry.node() + "\t" + entry.recipeCount() + "\t"
                    + (entry.closestRecipe() == null ? "" : entry.closestRecipe()) + "\t"
                    + String.join(" | ", missing));
                out.newLine();
            }
            for (Node node : report.unseeded()) {
                out.write("UNSEEDED\t" + node + "\t0\t\t");
                out.newLine();
            }
        }
    }

    static ResourceLocation itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
