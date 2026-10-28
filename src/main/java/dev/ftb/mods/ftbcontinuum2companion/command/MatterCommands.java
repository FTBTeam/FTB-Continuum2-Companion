package dev.ftb.mods.ftbcontinuum2companion.command;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbcontinuum2companion.verifier.Node;
import dev.ftb.mods.ftbcontinuum2companion.verifier.VerifierSeeds;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.loot.LootTable;

final class MatterCommands {
    private static final String DUMP_FILE = "continuum2_recipe_dump.jsonl";
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private MatterCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("matter").then(Commands.literal("dump").executes(ctx -> dump(ctx.getSource())));
    }

    private static int dump(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        Path file = server.getServerDirectory().resolve(DUMP_FILE);
        RegistryOps<JsonElement> ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        List<String> lines = new ArrayList<>();
        int recipes = 0;
        int recipeErrors = 0;
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            recipes++;
            JsonObject row = new JsonObject();
            row.addProperty("kind", "recipe");
            row.addProperty("id", holder.id().toString());
            ResourceLocation type =
                    BuiltInRegistries.RECIPE_TYPE.getKey(holder.value().getType());
            row.addProperty("type", type == null ? "minecraft:unknown" : type.toString());
            if (!encode(row, "recipe", () -> Recipe.CODEC.encodeStart(ops, holder.value()))) {
                recipeErrors++;
            }
            lines.add(GSON.toJson(row));
        }

        int tables = 0;
        int tableErrors = 0;
        Collection<ResourceLocation> keys = server.reloadableRegistries().getKeys(Registries.LOOT_TABLE);
        for (ResourceLocation id : new TreeSet<>(keys)) {
            LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, id));
            if (table == null || table == LootTable.EMPTY) {
                continue;
            }
            tables++;
            JsonObject row = new JsonObject();
            row.addProperty("kind", "loot");
            row.addProperty("id", id.toString());
            if (!encode(row, "table", () -> LootTable.DIRECT_CODEC.encodeStart(ops, table))) {
                tableErrors++;
            }
            lines.add(GSON.toJson(row));
        }

        for (Era era : TimeVaultEras.all()) {
            for (boolean peaceful : new boolean[] {false, true}) {
                Set<Node> seeds = VerifierSeeds.resolve(era.id(), peaceful, new ArrayList<>());
                JsonObject row = new JsonObject();
                row.addProperty("kind", "seed");
                row.addProperty("era", era.id());
                row.addProperty("peaceful", peaceful);
                JsonArray items = new JsonArray();
                seeds.stream().map(Node::toString).sorted().forEach(items::add);
                row.add("nodes", items);
                lines.add(GSON.toJson(row));
            }
        }

        int recipeCount = recipes;
        int recipeFailures = recipeErrors;
        int tableCount = tables;
        int tableFailures = tableErrors;
        Util.ioPool().execute(() -> {
            try {
                Files.write(file, lines, StandardCharsets.UTF_8);
                server.execute(() -> source.sendSuccess(
                        () -> Component.translatable(
                                        "commands.continuum2.matter.dump_done",
                                        recipeCount,
                                        recipeFailures,
                                        tableCount,
                                        tableFailures,
                                        file.toString())
                                .withStyle(ChatFormatting.GREEN),
                        true));
            } catch (IOException e) {
                server.execute(() -> source.sendFailure(
                        Component.translatable(CommandIo.WRITE_FAILED_KEY, file.toString(), e.getMessage())));
            }
        });
        return recipes;
    }

    private interface Encoder {
        DataResult<JsonElement> encode();
    }

    private static boolean encode(JsonObject row, String key, Encoder encoder) {
        try {
            DataResult<JsonElement> result = encoder.encode();
            if (result.result().isPresent()) {
                row.add(key, result.result().get());
                return true;
            }
            row.addProperty(
                    "error", result.error().map(DataResult.Error::message).orElse("unknown"));
        } catch (Exception | LinkageError e) {
            row.addProperty("error", e.toString());
        }
        return false;
    }
}
