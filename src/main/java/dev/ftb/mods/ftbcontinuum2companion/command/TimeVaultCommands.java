package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVaultFrequency;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TeamLookup;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultTeams;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

final class TimeVaultCommands {
    private TimeVaultCommands() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("timevault")
                .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
                .then(Commands.literal("orphans").executes(ctx -> orphans(ctx.getSource())))
                .then(Commands.literal("dump")
                        .then(Commands.argument("team", UuidArgument.uuid())
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> dump(
                                                ctx.getSource(),
                                                UuidArgument.getUuid(ctx, "team"),
                                                EntityArgument.getPlayer(ctx, "player"))))))
                .then(Commands.literal("rebase")
                        .then(Commands.argument("team", UuidArgument.uuid())
                                .executes(ctx -> rebase(ctx.getSource(), UuidArgument.getUuid(ctx, "team")))));
    }

    @Nullable
    private static Map<TimeVaultFrequency, TimeVaultPool> poolsWithFeedback(
            CommandSourceStack source, UUID teamId, boolean requireContents) {
        Map<TimeVaultFrequency, TimeVaultPool> pools =
                TimeVaultStorage.get(source.getServer()).peekPools(teamId);
        if (pools.isEmpty() || (requireContents && pools.values().stream().allMatch(TimeVaultPool::isEmpty))) {
            source.sendFailure(Component.translatable(
                    requireContents
                            ? "commands.continuum2.timevault.no_pool_contents"
                            : "commands.continuum2.timevault.no_pool",
                    teamId.toString()));
            return null;
        }
        return pools;
    }

    private static int info(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        TimeVaultStorage storage = TimeVaultStorage.get(source.getServer());

        if (storage.isSealed()) {
            source.sendFailure(Component.translatable("commands.continuum2.timevault.sealed"));
            return 0;
        }
        Optional<UUID> team = TeamLookup.poolKey(player);
        if (team.isEmpty()) {
            source.sendFailure(Component.translatable("commands.continuum2.timevault.no_team"));
            return 0;
        }
        Map<TimeVaultFrequency, TimeVaultPool> pools = storage.peekPools(team.get());
        if (pools.isEmpty()) {
            source.sendSuccess(
                    () -> Component.translatable(
                                    "commands.continuum2.timevault.no_pool_yet",
                                    team.get().toString())
                            .withStyle(ChatFormatting.GRAY),
                    false);
            return 0;
        }
        int used = 0;
        for (Map.Entry<TimeVaultFrequency, TimeVaultPool> entry : pools.entrySet()) {
            used += describe(source, team.get(), entry.getKey(), entry.getValue());
        }
        return used;
    }

    private static int describe(
            CommandSourceStack source, UUID teamId, TimeVaultFrequency frequency, TimeVaultPool pool) {
        List<Era> eras = TimeVaultEras.all();
        Set<String> knownEras = eras.stream().map(Era::id).collect(Collectors.toSet());
        Map<String, Integer> perEra = new HashMap<>();
        int used = 0;
        int unresolved = 0;
        int untracked = 0;

        for (int slot = 0; slot < TimeVaultPool.SIZE; slot++) {
            if (pool.isUnresolved(slot)) {
                unresolved++;
                continue;
            }
            if (pool.getStack(slot).isEmpty()) {
                continue;
            }
            used++;
            String eraId = pool.originEra(slot);
            if (eraId != null && knownEras.contains(eraId)) {
                perEra.merge(eraId, 1, Integer::sum);
            } else {
                untracked++;
            }
        }

        int finalUsed = used;
        int finalUnresolved = unresolved;
        source.sendSuccess(
                () -> Component.translatable(
                                "commands.continuum2.timevault.pool_header_frequency",
                                teamId.toString(),
                                frequency.displayName())
                        .withStyle(ChatFormatting.AQUA),
                false);
        source.sendSuccess(
                () -> (finalUnresolved > 0
                        ? Component.translatable(
                                        "commands.continuum2.timevault.slots_used_locked",
                                        finalUsed,
                                        TimeVaultPool.SIZE,
                                        finalUnresolved)
                                .withStyle(ChatFormatting.GOLD)
                        : Component.translatable(
                                        "commands.continuum2.timevault.slots_used", finalUsed, TimeVaultPool.SIZE)
                                .withStyle(ChatFormatting.WHITE)),
                false);

        for (Era era : eras) {
            int count = perEra.getOrDefault(era.id(), 0);
            if (count > 0) {
                source.sendSuccess(
                        () -> Component.translatable("commands.continuum2.timevault.era_count", era.id(), count)
                                .withStyle(ChatFormatting.GRAY),
                        false);
            }
        }
        if (untracked > 0) {
            int finalUntracked = untracked;
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.timevault.untracked", finalUntracked)
                            .withStyle(ChatFormatting.GRAY),
                    false);
        }
        return used;
    }

    private static int orphans(CommandSourceStack source) {
        List<UUID> orphaned = TimeVaultTeams.orphanedPools(source.getServer());
        if (orphaned.isEmpty()) {
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.timevault.no_orphans")
                            .withStyle(ChatFormatting.GREEN),
                    false);
            return 0;
        }
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.timevault.orphans_header", orphaned.size())
                        .withStyle(ChatFormatting.GOLD),
                false);
        TimeVaultStorage storage = TimeVaultStorage.get(source.getServer());
        for (UUID id : orphaned) {
            int used = 0;
            for (TimeVaultPool pool : storage.peekPools(id).values()) {
                for (int slot = 0; slot < TimeVaultPool.SIZE; slot++) {
                    if (!pool.getStack(slot).isEmpty() || pool.isUnresolved(slot)) {
                        used++;
                    }
                }
            }
            int finalUsed = used;
            source.sendSuccess(
                    () -> Component.translatable("commands.continuum2.timevault.orphan_entry", id.toString(), finalUsed)
                            .withStyle(ChatFormatting.GRAY),
                    false);
        }
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.timevault.orphans_hint")
                        .withStyle(ChatFormatting.YELLOW),
                false);
        return orphaned.size();
    }

    private static int dump(CommandSourceStack source, UUID teamId, ServerPlayer target) {
        MinecraftServer server = source.getServer();
        Map<TimeVaultFrequency, TimeVaultPool> pools = poolsWithFeedback(source, teamId, true);
        if (pools == null) {
            return 0;
        }

        int moved = 0;
        int locked = 0;
        for (TimeVaultPool pool : pools.values()) {
            for (int slot = 0; slot < TimeVaultPool.SIZE; slot++) {
                if (pool.isUnresolved(slot)) {
                    locked++;
                    continue;
                }
                ItemStack stack = pool.getStack(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack copy = stack.copy();
                if (!pool.setStack(slot, ItemStack.EMPTY, null)) {
                    continue;
                }
                if (!target.getInventory().add(copy)) {
                    target.drop(copy, false);
                }
                moved++;
            }
        }
        if (moved > 0) {
            TimeVaultStorage.get(server).markChanged(server);
        }

        int finalMoved = moved;
        int finalLocked = locked;
        String targetName = target.getName().getString();
        source.sendSuccess(
                () -> (finalLocked > 0
                                ? Component.translatable(
                                        "commands.continuum2.timevault.dumped_locked",
                                        finalMoved,
                                        teamId.toString(),
                                        targetName,
                                        finalLocked)
                                : Component.translatable(
                                        "commands.continuum2.timevault.dumped",
                                        finalMoved,
                                        teamId.toString(),
                                        targetName))
                        .withStyle(ChatFormatting.GREEN),
                true);
        return moved;
    }

    private static int rebase(CommandSourceStack source, UUID teamId) {
        MinecraftServer server = source.getServer();
        Map<TimeVaultFrequency, TimeVaultPool> pools = poolsWithFeedback(source, teamId, false);
        if (pools == null) {
            return 0;
        }

        int changed = 0;
        for (TimeVaultPool pool : pools.values()) {
            for (int slot = 0; slot < TimeVaultPool.SIZE; slot++) {
                if (pool.isUnresolved(slot) || pool.getStack(slot).isEmpty()) {
                    continue;
                }
                String current = ItemEraResolver.resolveId(pool.getStack(slot));
                if (!Objects.equals(current, pool.originEra(slot)) && pool.setOriginEra(slot, current)) {
                    changed++;
                }
            }
        }
        if (changed > 0) {
            TimeVaultStorage.get(server).markChanged(server);
        }

        int finalChanged = changed;
        source.sendSuccess(
                () -> Component.translatable("commands.continuum2.timevault.rebased", finalChanged, teamId.toString())
                        .withStyle(ChatFormatting.GOLD),
                true);
        return changed;
    }
}
