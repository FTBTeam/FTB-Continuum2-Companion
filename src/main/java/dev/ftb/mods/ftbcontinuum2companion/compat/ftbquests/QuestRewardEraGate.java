package dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.VaultRules;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TeamLookup;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultPool;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class QuestRewardEraGate {
    private static final Logger LOGGER = LoggerFactory.getLogger(QuestRewardEraGate.class);

    private static final String PARKED_KEY = "continuum2.quest.reward_parked";
    private static final String LOST_KEY = "continuum2.quest.reward_no_vault";

    private static boolean warnedNoVault;

    private QuestRewardEraGate() {}

    public static ItemStack filter(@Nullable ServerPlayer player, @Nullable Level level, ItemStack stack) {
        if (stack.isEmpty() || !CompanionConfig.questRewardEraGate()) {
            return stack;
        }
        Level where = level != null ? level : (player == null ? null : player.level());
        if (where == null || where.isClientSide()) {
            return stack;
        }
        Optional<Era> here = TimeVaultEras.eraFor(where);
        Optional<Era> belongs = ItemEraResolver.resolve(stack);
        if (here.isEmpty() || belongs.isEmpty() || TimeVaultEras.visibleIn(belongs.get(), here.get())) {
            return stack;
        }
        return park(player, where, stack, belongs.get(), here.get());
    }

    private static ItemStack park(@Nullable ServerPlayer player, Level level, ItemStack stack, Era belongs, Era here) {
        MinecraftServer server = level.getServer();
        UUID team = player == null ? null : TeamLookup.poolKey(player).orElse(null);
        TimeVaultPool pool = server == null || team == null
                ? null
                : TimeVaultStorage.get(server).pool(team);
        if (pool == null) {
            if (!warnedNoVault) {
                warnedNoVault = true;
                LOGGER.warn(
                        "[quests] {} is a {} reward claimed in {}, and there is no vault pool to hold it;"
                                + " it is handed over as it is",
                        stack,
                        belongs.id(),
                        here.id());
            }
            if (player != null) {
                player.sendSystemMessage(Component.translatable(
                                LOST_KEY, stack.getHoverName(), Component.translatable(belongs.nameKey()))
                        .withStyle(ChatFormatting.RED));
            }
            return stack;
        }

        ItemStack left = stack.copy();
        for (int slot = 0; slot < TimeVaultPool.SIZE && !left.isEmpty(); slot++) {
            if (pool.isUnresolved(slot)) {
                continue;
            }
            ItemStack existing = pool.getStack(slot);
            int limit = Math.min(VaultRules.SLOT_LIMIT, left.getMaxStackSize());
            if (existing.isEmpty()) {
                int moved = Math.min(limit, left.getCount());
                if (pool.setStack(slot, left.copyWithCount(moved), belongs.id())) {
                    left.shrink(moved);
                }
                continue;
            }
            if (!ItemStack.isSameItemSameComponents(existing, left)
                    || !Objects.equals(pool.originEra(slot), belongs.id())) {
                continue;
            }
            int room = limit - existing.getCount();
            if (room <= 0) {
                continue;
            }
            int moved = Math.min(room, left.getCount());
            ItemStack merged = existing.copy();
            merged.grow(moved);
            if (pool.setStack(slot, merged, belongs.id())) {
                left.shrink(moved);
            }
        }

        int parked = stack.getCount() - left.getCount();
        if (parked > 0) {
            TimeVaultStorage.get(server).markChanged(server);
            if (player != null) {
                player.sendSystemMessage(Component.translatable(
                                PARKED_KEY,
                                stack.copyWithCount(parked).getHoverName(),
                                Component.translatable(belongs.nameKey()))
                        .withStyle(ChatFormatting.AQUA));
            }
        }
        return left;
    }
}
