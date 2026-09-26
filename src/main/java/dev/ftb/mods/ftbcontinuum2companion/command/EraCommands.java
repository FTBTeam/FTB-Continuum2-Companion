package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ContainerItems;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;

final class EraCommands {
    private static final String DUMP_FILE = "continuum2_era_dump.tsv";
    private static final String REGISTRY_DUMP_FILE = "continuum2_registry_dump.tsv";
    private static final int CONTAINER_PREVIEW = 40;

    private EraCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("era")
                .then(Commands.literal("item").executes(ctx -> heldItem(ctx.getSource())))
                .then(Commands.literal("dimension").executes(ctx -> dimension(ctx.getSource())))
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("containers").executes(ctx -> containers(ctx.getSource())))
                .then(Commands.literal("dump").executes(ctx -> dump(ctx.getSource())));
    }

    private static String joinedTags(ItemStack stack, String separator, String empty) {
        String joined = stack.getTags()
                .map(TagKey::location)
                .map(ResourceLocation::toString)
                .sorted()
                .collect(Collectors.joining(separator));
        return joined.isEmpty() ? empty : joined;
    }

    private static int list(CommandSourceStack source) {
        List<Era> eras = TimeVaultEras.all();
        if (eras.isEmpty()) {
            source.sendFailure(Component.translatable("commands.continuum2.era.none_loaded"));
            return 0;
        }
        source.sendSuccess(
                () -> Component.translatable(
                                "commands.continuum2.era.list_header",
                                TimeVaultEras.generation(),
                                CompanionConfig.untaggedItemEra())
                        .withStyle(ChatFormatting.AQUA),
                false);
        for (Era era : eras) {
            source.sendSuccess(
                    () -> Component.translatable(
                            "commands.continuum2.era.list_entry",
                            era.order(),
                            era.id(),
                            ItemEraResolver.tagFor(era).location().toString(),
                            era.dimensions().size(),
                            era.dimensionTypes().size(),
                            era.patterns().size()),
                    false);
        }
        return eras.size();
    }

    private static int heldItem(CommandSourceStack source) throws CommandSyntaxException {
        Optional<ItemStack> held = CommandIo.heldItem(source, "commands.continuum2.era.hold_item");
        if (held.isEmpty()) {
            return 0;
        }
        ItemStack stack = held.get();
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Optional<Era> tagged = ItemEraResolver.bestTagged(TimeVaultEras.all(), stack);
        Optional<Era> resolved = ItemEraResolver.resolve(stack);
        String resolvedId = resolved.map(Era::id).orElse("<none>");

        source.sendSuccess(
                () -> (tagged.isPresent()
                        ? Component.translatable("commands.continuum2.era.item_tagged", id.toString(), resolvedId)
                                .withStyle(ChatFormatting.GREEN)
                        : Component.translatable(
                                        "commands.continuum2.era.item_untagged",
                                        id.toString(),
                                        resolvedId,
                                        CompanionConfig.untaggedItemEra())
                                .withStyle(ChatFormatting.GOLD)),
                false);

        String tags = joinedTags(stack, ", ", "<no tags>");
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.era.item_tags", tags)
                        .withStyle(ChatFormatting.GRAY),
                false);
        if (ItemEraResolver.isForbidden(stack)) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.era.item_forbidden",
                                    ItemEraResolver.VAULT_FORBIDDEN.location().toString())
                            .withStyle(ChatFormatting.RED),
                    false);
        }
        String containerReason = ContainerItems.reason(stack);
        if (ContainerItems.holdsItems(stack)) {
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.era.item_container", containerReason)
                            .withStyle(ChatFormatting.RED),
                    false);
        } else if ("allowed".equals(containerReason)) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.era.item_allowed_container",
                                    ItemEraResolver.VAULT_ALLOWED.location().toString())
                            .withStyle(ChatFormatting.GREEN),
                    false);
        }
        return 1;
    }

    private static int dimension(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        ResourceLocation dimension = level.dimension().location();
        ResourceLocation type = TimeVaultEras.dimensionTypeKey(level).location();
        Optional<Era> era = TimeVaultEras.eraFor(level);

        source.sendSuccess(
                () -> Component.translatable(
                                "commands.continuum2.era.dimension_result",
                                dimension.toString(),
                                era.map(Era::id).orElse("UNANCHORED"))
                        .withStyle(era.isPresent() ? ChatFormatting.GREEN : ChatFormatting.GOLD),
                false);
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.era.dimension_type", type.toString())
                        .withStyle(ChatFormatting.GRAY),
                false);
        if (era.isEmpty()) {
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.era.dimension_unanchored")
                            .withStyle(ChatFormatting.GRAY),
                    false);
        }
        return era.isPresent() ? 1 : 0;
    }

    private static int containers(CommandSourceStack source) {
        List<String> detected = BuiltInRegistries.ITEM.stream()
                .filter(ContainerItems::isContainerType)
                .filter(item -> !ItemEraResolver.isForbidden(new ItemStack(item)))
                .filter(item -> !ItemEraResolver.isAllowedContainer(new ItemStack(item)))
                .map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
                .sorted()
                .toList();

        DebugLog.append(
                source.getServer(),
                "era containers: " + detected.size() + " runtime container items not in #"
                        + ItemEraResolver.VAULT_FORBIDDEN.location(),
                detected);

        source.sendSuccess(
                () -> Component.translatable(
                                "commands.continuum2.era.containers_header",
                                detected.size(),
                                ItemEraResolver.VAULT_FORBIDDEN.location().toString())
                        .withStyle(ChatFormatting.AQUA),
                false);
        for (String id : detected.stream().limit(CONTAINER_PREVIEW).toList()) {
            source.sendSuccess(() -> Component.literal(id).withStyle(ChatFormatting.GRAY), false);
        }
        if (detected.size() > CONTAINER_PREVIEW) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.era.containers_more",
                                    detected.size() - CONTAINER_PREVIEW,
                                    DebugLog.FILE_NAME)
                            .withStyle(ChatFormatting.GRAY),
                    false);
        }
        return detected.size();
    }

    private static String containerColumn(ItemStack stack) {
        return ContainerItems.reason(stack);
    }

    private static int dumpRegistries(MinecraftServer server) {
        List<String> rows = new ArrayList<>();
        rows.add("kind" + "\t" + "id" + "\t" + "tags");
        for (Fluid fluid : BuiltInRegistries.FLUID) {
            ResourceLocation id = BuiltInRegistries.FLUID.getKey(fluid);
            if (id == null || fluid == Fluids.EMPTY) {
                continue;
            }
            String tags = fluid.builtInRegistryHolder()
                    .tags()
                    .map(TagKey::location)
                    .map(ResourceLocation::toString)
                    .sorted()
                    .collect(Collectors.joining(","));
            rows.add("fluid" + "\t" + id + "\t" + tags);
        }
        if (ModList.get().isLoaded("mekanism")) {
            rows.addAll(chemicalRows());
        }
        rows.sort(Comparator.naturalOrder());
        Path file = server.getServerDirectory().resolve(REGISTRY_DUMP_FILE);
        try {
            Files.write(file, rows, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return 0;
        }
        return rows.size() - 1;
    }

    private static List<String> chemicalRows() {
        List<String> rows = new ArrayList<>();
        try {
            for (mekanism.api.chemical.Chemical chemical : mekanism.api.MekanismAPI.CHEMICAL_REGISTRY) {
                ResourceLocation id = mekanism.api.MekanismAPI.CHEMICAL_REGISTRY.getKey(chemical);
                if (id == null
                        || chemical
                                == mekanism.api.MekanismAPI.CHEMICAL_REGISTRY.get(
                                        mekanism.api.MekanismAPI.EMPTY_CHEMICAL_NAME)) {
                    continue;
                }
                rows.add("chemical" + "\t" + id + "\t" + "");
            }
        } catch (Exception | LinkageError ignored) {
        }
        return rows;
    }

    private static int dump(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        Path file = server.getServerDirectory().resolve(DUMP_FILE);

        List<String> rows = new ArrayList<>();
        rows.add("item\tresolved_era\ttagged_era\tforbidden\ttags\tcontainer");
        List<Item> items = BuiltInRegistries.ITEM.stream()
                .sorted(Comparator.comparing(
                        item -> BuiltInRegistries.ITEM.getKey(item).toString()))
                .toList();
        for (Item item : items) {
            ItemStack stack = new ItemStack(item);
            Optional<Era> tagged = ItemEraResolver.bestTagged(TimeVaultEras.all(), stack);
            rows.add(BuiltInRegistries.ITEM.getKey(item)
                    + "\t" + ItemEraResolver.resolve(stack).map(Era::id).orElse("")
                    + "\t" + tagged.map(Era::id).orElse("")
                    + "\t" + (ItemEraResolver.isForbidden(stack) ? "yes" : "")
                    + "\t" + joinedTags(stack, ",", "")
                    + "\t" + containerColumn(stack));
        }

        int registryRows = dumpRegistries(server);
        int total = rows.size() - 1;
        Util.ioPool().execute(() -> {
            try {
                Files.write(file, rows, StandardCharsets.UTF_8);
                server.execute(() -> source.sendSuccess(
                        () -> Component.translatable("commands.continuum2.era.dump_done", total, file.toString())
                                .withStyle(ChatFormatting.GREEN),
                        true));
            } catch (IOException e) {
                server.execute(() -> source.sendFailure(
                        Component.translatable(CommandIo.WRITE_FAILED_KEY, file.toString(), e.getMessage())));
            }
        });
        return total;
    }
}
