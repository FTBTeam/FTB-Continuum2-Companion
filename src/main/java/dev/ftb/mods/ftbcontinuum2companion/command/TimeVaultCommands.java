package dev.ftb.mods.ftbcontinuum2companion.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TeamLookup;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultTeams;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

final class TimeVaultCommands {
    private TimeVaultCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("timevault")
            .then(Commands.literal("info").executes(ctx -> info(ctx.getSource())))
            .then(Commands.literal("orphans").executes(ctx -> orphans(ctx.getSource())))
            .then(Commands.literal("dump")
                .then(Commands.argument("team", StringArgumentType.word())
                    .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> dump(ctx.getSource(),
                            StringArgumentType.getString(ctx, "team"),
                            EntityArgument.getPlayer(ctx, "player"))))))
            .then(Commands.literal("rebase")
                .then(Commands.argument("team", StringArgumentType.word())
                    .executes(ctx -> rebase(ctx.getSource(), StringArgumentType.getString(ctx, "team")))));
    }

    private static Optional<UUID> parseUuid(CommandSourceStack source, String raw) {
        try {
            return Optional.of(UUID.fromString(raw));
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("Not a team UUID: " + raw));
            return Optional.empty();
        }
    }

    private static int info(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        MinecraftServer server = source.getServer();
        TimeVaultStorage storage = TimeVaultStorage.get(server);

        if (storage.isSealed()) {
            source.sendFailure(Component.literal("Storage is SEALED; the pool file failed to load and is not being written."));
            return 0;
        }
        Optional<UUID> team = TeamLookup.poolKey(player);
        if (team.isEmpty()) {
            source.sendFailure(Component.literal("You are not on a team."));
            return 0;
        }
        TimeVaultPool pool = storage.peekPool(team.get());
        if (pool == null) {
            source.sendSuccess(() -> Component.literal("Team " + team.get() + " has no pool yet.")
                .withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        return describe(source, team.get(), pool);
    }

    private static int describe(CommandSourceStack source, UUID teamId, TimeVaultPool pool) {
        int used = 0;
        int unresolved = 0;
        int[] perEra = new int[TimeVaultEras.all().size()];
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
            Optional<Era> era = TimeVaultEras.byId(pool.originEra(slot));
            if (era.isPresent()) {
                perEra[TimeVaultEras.all().indexOf(era.get())]++;
            } else {
                untracked++;
            }
        }

        int finalUsed = used;
        int finalUnresolved = unresolved;
        source.sendSuccess(() -> Component.literal("Pool " + teamId).withStyle(ChatFormatting.AQUA), false);
        source.sendSuccess(() -> Component.literal("  " + finalUsed + "/" + TimeVaultPool.SIZE + " slots used"
            + (finalUnresolved > 0 ? ", " + finalUnresolved + " locked (unreadable item data)" : ""))
            .withStyle(finalUnresolved > 0 ? ChatFormatting.GOLD : ChatFormatting.WHITE), false);

        List<Era> eras = TimeVaultEras.all();
        for (int i = 0; i < eras.size(); i++) {
            int count = perEra[i];
            Era era = eras.get(i);
            if (count > 0) {
                source.sendSuccess(() -> Component.literal("  " + era.id() + ": " + count).withStyle(ChatFormatting.GRAY), false);
            }
        }
        if (untracked > 0) {
            int finalUntracked = untracked;
            source.sendSuccess(() -> Component.literal("  no recorded era: " + finalUntracked
                + " (visible everywhere until the next reconcile)").withStyle(ChatFormatting.GRAY), false);
        }
        return used;
    }

    private static int orphans(CommandSourceStack source) {
        List<UUID> orphaned = TimeVaultTeams.orphanedPools(source.getServer());
        if (orphaned.isEmpty()) {
            source.sendSuccess(() -> Component.literal("No orphaned pools.").withStyle(ChatFormatting.GREEN), false);
            return 0;
        }
        source.sendSuccess(() -> Component.literal(orphaned.size()
            + " orphaned pool(s) — team deleted but contents kept:").withStyle(ChatFormatting.GOLD), false);
        TimeVaultStorage storage = TimeVaultStorage.get(source.getServer());
        for (UUID id : orphaned) {
            TimeVaultPool pool = storage.peekPool(id);
            int used = 0;
            for (int slot = 0; slot < TimeVaultPool.SIZE; slot++) {
                if (pool != null && (!pool.getStack(slot).isEmpty() || pool.isUnresolved(slot))) {
                    used++;
                }
            }
            int finalUsed = used;
            source.sendSuccess(() -> Component.literal("  " + id + "  (" + finalUsed + " slots)")
                .withStyle(ChatFormatting.GRAY), false);
        }
        source.sendSuccess(() -> Component.literal("Recover with /continuum2 timevault dump <uuid> <player>")
            .withStyle(ChatFormatting.YELLOW), false);
        return orphaned.size();
    }

    /**
     * Hands an orphaned pool's contents to a player and clears it. Deliberately manual and
     * operator-driven: automatic redistribution on disband would run twice and duplicate.
     */
    private static int dump(CommandSourceStack source, String rawTeam, ServerPlayer target) {
        Optional<UUID> parsed = parseUuid(source, rawTeam);
        if (parsed.isEmpty()) {
            return 0;
        }
        MinecraftServer server = source.getServer();
        TimeVaultStorage storage = TimeVaultStorage.get(server);
        TimeVaultPool pool = storage.peekPool(parsed.get());
        if (pool == null || pool.isEmpty()) {
            source.sendFailure(Component.literal("No pool with contents for " + parsed.get()));
            return 0;
        }

        int moved = 0;
        int locked = 0;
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
        storage.markChangedAndFlush(server);

        int finalMoved = moved;
        int finalLocked = locked;
        source.sendSuccess(() -> Component.literal("Moved " + finalMoved + " stacks from pool " + parsed.get()
            + " to " + target.getName().getString()
            + (finalLocked > 0 ? "; " + finalLocked + " slots left in place (unreadable item data)" : ""))
            .withStyle(ChatFormatting.GREEN), true);
        return moved;
    }

    /**
     * Re-derives recorded eras from current tags in the direction the normal reconcile refuses:
     * this may move an era later and therefore reduce where a stack is visible, which is why it
     * is admin-only and explicitly opt-in.
     */
    private static int rebase(CommandSourceStack source, String rawTeam) {
        Optional<UUID> parsed = parseUuid(source, rawTeam);
        if (parsed.isEmpty()) {
            return 0;
        }
        MinecraftServer server = source.getServer();
        TimeVaultStorage storage = TimeVaultStorage.get(server);
        TimeVaultPool pool = storage.peekPool(parsed.get());
        if (pool == null) {
            source.sendFailure(Component.literal("No pool for " + parsed.get()));
            return 0;
        }

        int changed = 0;
        for (int slot = 0; slot < TimeVaultPool.SIZE; slot++) {
            if (pool.isUnresolved(slot) || pool.getStack(slot).isEmpty()) {
                continue;
            }
            String current = ItemEraResolver.resolveId(pool.getStack(slot));
            if (!java.util.Objects.equals(current, pool.originEra(slot)) && pool.setOriginEra(slot, current)) {
                changed++;
            }
        }
        storage.markChangedAndFlush(server);

        int finalChanged = changed;
        source.sendSuccess(() -> Component.literal("Rebased " + finalChanged + " entries in pool " + parsed.get()
            + " onto current era tags").withStyle(ChatFormatting.GOLD), true);
        return changed;
    }
}
