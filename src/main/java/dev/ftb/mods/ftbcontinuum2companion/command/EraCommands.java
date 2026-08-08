package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class EraCommands {
    private static final String DUMP_FILE = "continuum2_era_dump.tsv";

    private EraCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("era")
            .then(Commands.literal("item").executes(ctx -> heldItem(ctx.getSource())))
            .then(Commands.literal("dimension").executes(ctx -> dimension(ctx.getSource())))
            .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
            .then(Commands.literal("dump").executes(ctx -> dump(ctx.getSource())));
    }

    private static int list(CommandSourceStack source) {
        List<Era> eras = TimeVaultEras.all();
        if (eras.isEmpty()) {
            source.sendFailure(Component.literal("No eras are loaded."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Eras (generation " + TimeVaultEras.generation() + "), untagged fallback = "
            + CompanionConfig.untaggedItemEra()).withStyle(ChatFormatting.AQUA), false);
        for (Era era : eras) {
            source.sendSuccess(() -> Component.literal("  " + era.order() + "  " + era.id()
                + "  tag #" + ItemEraResolver.tagFor(era).location()
                + "  dims=" + era.dimensions().size()
                + " types=" + era.dimensionTypes().size()
                + " patterns=" + era.patterns().size()), false);
        }
        return eras.size();
    }

    private static int heldItem(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            source.sendFailure(Component.literal("Hold an item to resolve its era."));
            return 0;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Optional<Era> tagged = taggedEra(stack);
        Optional<Era> resolved = ItemEraResolver.resolve(stack);

        source.sendSuccess(() -> Component.literal(id + " -> "
            + resolved.map(Era::id).orElse("<none>")
            + (tagged.isEmpty() ? "  (untagged, fallback " + CompanionConfig.untaggedItemEra() + ")" : "  (tagged)"))
            .withStyle(tagged.isPresent() ? ChatFormatting.GREEN : ChatFormatting.GOLD), false);

        String tags = stack.getTags().map(TagKey::location).map(ResourceLocation::toString).sorted()
            .reduce((a, b) -> a + ", " + b).orElse("<no tags>");
        source.sendSuccess(() -> Component.literal("  tags: " + tags).withStyle(ChatFormatting.GRAY), false);
        if (ItemEraResolver.isForbidden(stack)) {
            source.sendSuccess(() -> Component.literal("  FORBIDDEN: carries #" + ItemEraResolver.VAULT_FORBIDDEN.location()
                + " and can never enter a vault").withStyle(ChatFormatting.RED), false);
        }
        return 1;
    }

    private static Optional<Era> taggedEra(ItemStack stack) {
        Era best = null;
        for (Era era : TimeVaultEras.all()) {
            if (stack.is(ItemEraResolver.tagFor(era)) && (best == null || era.order() < best.order())) {
                best = era;
            }
        }
        return Optional.ofNullable(best);
    }

    private static int dimension(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        ResourceLocation dimension = level.dimension().location();
        ResourceLocation type = TimeVaultEras.dimensionTypeKey(level).location();
        Optional<Era> era = TimeVaultEras.eraFor(level);

        source.sendSuccess(() -> Component.literal(dimension + " -> " + era.map(Era::id).orElse("UNANCHORED"))
            .withStyle(era.isPresent() ? ChatFormatting.GREEN : ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.literal("  dimension type: " + type).withStyle(ChatFormatting.GRAY), false);
        if (era.isEmpty()) {
            source.sendSuccess(() -> Component.literal("  No era claims this dimension; vaults here open with every slot locked.")
                .withStyle(ChatFormatting.GRAY), false);
        }
        return era.isPresent() ? 1 : 0;
    }

    private static int dump(CommandSourceStack source) {
        Path file = source.getServer().getServerDirectory().resolve(DUMP_FILE);
        int written = 0;
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write("item\tresolved_era\ttagged_era\tforbidden\ttags");
            out.newLine();
            List<Item> items = BuiltInRegistries.ITEM.stream()
                .sorted(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()))
                .toList();
            for (Item item : items) {
                ItemStack stack = new ItemStack(item);
                Optional<Era> tagged = taggedEra(stack);
                out.write(BuiltInRegistries.ITEM.getKey(item).toString());
                out.write('\t');
                out.write(ItemEraResolver.resolve(stack).map(Era::id).orElse(""));
                out.write('\t');
                out.write(tagged.map(Era::id).orElse(""));
                out.write('\t');
                out.write(ItemEraResolver.isForbidden(stack) ? "yes" : "");
                out.write('\t');
                out.write(stack.getTags().map(TagKey::location).map(ResourceLocation::toString).sorted()
                    .reduce((a, b) -> a + "," + b).orElse(""));
                out.newLine();
                written++;
            }
        } catch (IOException e) {
            source.sendFailure(Component.literal("Could not write " + file + ": " + e.getMessage()));
            return 0;
        }
        int total = written;
        source.sendSuccess(() -> Component.literal("Wrote " + total + " items to " + file)
            .withStyle(ChatFormatting.GREEN), true);
        return total;
    }
}
