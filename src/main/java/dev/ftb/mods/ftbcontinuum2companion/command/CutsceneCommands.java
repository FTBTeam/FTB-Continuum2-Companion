package dev.ftb.mods.ftbcontinuum2companion.command;

import com.breakinblocks.directorscamera.anchor.AnchorIndex;
import com.breakinblocks.directorscamera.cutscene.CameraPos;
import com.breakinblocks.directorscamera.cutscene.CutsceneApi;
import com.breakinblocks.directorscamera.cutscene.CutsceneDefinition;
import com.breakinblocks.directorscamera.cutscene.CutsceneFrame;
import com.breakinblocks.directorscamera.cutscene.CutsceneRegistry;
import com.breakinblocks.directorscamera.cutscene.FrameSource;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class CutsceneCommands {
    private static final double FIXED_RANGE = 64.0;

    private CutsceneCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("cutscene")
                .then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
                .then(Commands.literal("play")
                        .then(Commands.argument("id", StringArgumentType.greedyString())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(ids(), builder))
                                .executes(ctx -> play(ctx.getSource(), StringArgumentType.getString(ctx, "id")))));
    }

    private static Set<String> ids() {
        return CutsceneRegistry.ids();
    }

    private static int list(CommandSourceStack source) {
        Set<String> ids = ids();
        source.sendSuccess(() -> Component.translatable("commands.continuum2.cutscene.list_header", ids.size()), false);
        for (String id : ids) {
            CutsceneDefinition definition = CutsceneRegistry.get(id);
            if (definition == null) {
                continue;
            }
            MutableComponent line = Component.literal("  " + id + " ")
                    .append(Component.literal("(" + describe(definition) + ") ").withStyle(ChatFormatting.GRAY))
                    .append(link(
                            Component.translatable("commands.continuum2.cutscene.play_link"),
                            "/continuum2 cutscene play " + id));
            source.sendSuccess(() -> line, false);
        }
        return ids.size();
    }

    private static String describe(CutsceneDefinition definition) {
        FrameSource frame = definition.getFrameSource();
        int seconds = Math.round(definition.getDuration() / 20.0F);
        String where = frame == null
                ? absoluteStart(definition).map(CutsceneCommands::format).orElse("absolute")
                : frame.describe();
        return where + ", " + seconds + "s";
    }

    private static int play(CommandSourceStack source, String rawId) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String id = rawId.trim();
        CutsceneDefinition definition = CutsceneRegistry.get(id);
        if (definition == null) {
            source.sendFailure(Component.translatable("commands.continuum2.cutscene.unknown", id));
            return 0;
        }
        FrameSource frame = definition.getFrameSource();
        if (frame == null) {
            Optional<Vec3> start = absoluteStart(definition);
            if (start.isPresent() && !near(player, start.get())) {
                refuse(
                        source,
                        Component.translatable("commands.continuum2.cutscene.needs_position", id, format(start.get())),
                        List.of(teleport(player.serverLevel().dimension(), start.get())));
                return 0;
            }
        } else if (frame instanceof FrameSource.Fixed fixed) {
            Vec3 origin = fixed.frame().origin();
            if (!near(player, origin)) {
                refuse(
                        source,
                        Component.translatable("commands.continuum2.cutscene.needs_position", id, format(origin)),
                        List.of(teleport(player.serverLevel().dimension(), origin)));
                return 0;
            }
        } else if (frame instanceof FrameSource.Anchor anchor) {
            if (anchor.resolve(player).isEmpty()) {
                List<Component> links = new ArrayList<>();
                for (ServerLevel level : source.getServer().getAllLevels()) {
                    for (CutsceneFrame found : AnchorIndex.all(level, anchor.anchorId())) {
                        links.add(teleport(level.dimension(), found.origin()));
                    }
                }
                Component reason = links.isEmpty()
                        ? Component.translatable("commands.continuum2.cutscene.no_anchor", id, anchor.anchorId())
                        : Component.translatable(
                                "commands.continuum2.cutscene.needs_anchor", id, anchor.anchorId(), (int)
                                        anchor.maxDistance());
                refuse(source, reason, links);
                return 0;
            }
        } else if (frame instanceof FrameSource.Structure structure) {
            if (structure.resolve(player).isEmpty()) {
                String target = structure.structureId() == null
                        ? ""
                        : structure.structureId().toString();
                List<Component> links = target.isEmpty()
                        ? List.of()
                        : List.of(suggest(
                                Component.translatable("commands.continuum2.cutscene.locate_link", target),
                                "/locate structure " + target));
                refuse(
                        source,
                        Component.translatable(
                                "commands.continuum2.cutscene.needs_structure",
                                id,
                                target.isEmpty()
                                        ? Component.translatable("commands.continuum2.cutscene.any_structure")
                                        : Component.literal(target)),
                        links);
                return 0;
            }
        }
        if (!CutsceneApi.play(player, definition)) {
            source.sendFailure(Component.translatable("commands.continuum2.cutscene.failed", id));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.continuum2.cutscene.playing", id), false);
        return 1;
    }

    private static Optional<Vec3> absoluteStart(CutsceneDefinition definition) {
        List<CameraPos> keyframes = definition.getPath().getKeyframes();
        return keyframes.isEmpty()
                ? Optional.empty()
                : Optional.of(keyframes.get(0).pos());
    }

    private static boolean near(ServerPlayer player, Vec3 target) {
        return player.position().distanceToSqr(target) <= FIXED_RANGE * FIXED_RANGE;
    }

    private static void refuse(CommandSourceStack source, Component reason, List<Component> links) {
        source.sendFailure(reason);
        for (Component link : links) {
            source.sendSuccess(() -> Component.literal("  ").append(link), false);
        }
    }

    private static Component teleport(ResourceKey<Level> dimension, Vec3 pos) {
        String command = String.format(
                Locale.ROOT, "/execute in %s run tp @s %.1f %.1f %.1f", dimension.location(), pos.x, pos.y, pos.z);
        return link(
                Component.translatable(
                        "commands.continuum2.cutscene.teleport_link",
                        dimension.location().toString(),
                        format(pos)),
                command);
    }

    private static String format(Vec3 pos) {
        return String.format(Locale.ROOT, "%.0f %.0f %.0f", pos.x, pos.y, pos.z);
    }

    private static MutableComponent link(Component text, String command) {
        return Component.literal("[")
                .append(text)
                .append("]")
                .withStyle(Style.EMPTY
                        .withColor(ChatFormatting.AQUA)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    private static MutableComponent suggest(Component text, String command) {
        return Component.literal("[")
                .append(text)
                .append("]")
                .withStyle(Style.EMPTY
                        .withColor(ChatFormatting.AQUA)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, command))
                        .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }
}
