package dev.ftb.mods.ftbcontinuum2companion.compat.ftbquests;

import dev.architectury.event.CompoundEventResult;
import dev.architectury.event.EventResult;
import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.EraSync;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.ItemEraResolver;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbquests.events.ClaimRewardEvent;
import dev.ftb.mods.ftbquests.events.OpenLootCrateEvent;
import dev.ftb.mods.ftbquests.quest.loot.LootCrate;
import dev.ftb.mods.ftbquests.quest.loot.RewardTable;
import dev.ftb.mods.ftbquests.quest.loot.WeightedReward;
import dev.ftb.mods.ftbquests.quest.reward.ItemReward;
import dev.ftb.mods.ftbquests.quest.reward.RandomReward;
import dev.ftb.mods.ftbquests.quest.reward.Reward;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class QuestRewardEraGate {
    private QuestRewardEraGate() {}

    public static void init() {
        OpenLootCrateEvent.EVENT.register(QuestRewardEraGate::onOpenLootCrate);
        ClaimRewardEvent.Pre.EVENT.register(QuestRewardEraGate::onClaim);
        ClaimRewardEvent.GrantItem.EVENT.register(QuestRewardEraGate::onGrantItem);
    }

    private static CompoundEventResult<Optional<Component>> onOpenLootCrate(
            @Nullable Player player,
            UUID playerId,
            Level level,
            LootCrate crate,
            @Nullable BlockEntity opener,
            boolean simulate) {
        if (!CompanionConfig.questRewardEraGate()) {
            return CompoundEventResult.pass();
        }
        return tableRefusal(crate.getTable(), level, "continuum2.quest.crate_wrong_era")
                .map(OpenLootCrateEvent::fail)
                .orElseGet(CompoundEventResult::pass);
    }

    private static EventResult onClaim(Reward reward, ServerPlayer player) {
        if (!CompanionConfig.questRewardEraGate() || !(reward instanceof RandomReward random)) {
            return EventResult.pass();
        }
        return refuse(player, tableRefusal(random.getTable(), player.level(), "continuum2.quest.reward_wrong_era"));
    }

    private static EventResult onGrantItem(
            @Nullable ServerPlayer player,
            UUID playerId,
            @Nullable ServerLevel level,
            @Nullable BlockEntity opener,
            ItemStack stack) {
        if (!CompanionConfig.questRewardEraGate()) {
            return EventResult.pass();
        }
        return refuse(player, itemRefusal(stack, level, "continuum2.quest.reward_wrong_era"));
    }

    private static EventResult refuse(@Nullable ServerPlayer player, Optional<Component> refusal) {
        if (refusal.isEmpty()) {
            return EventResult.pass();
        }
        if (player != null) {
            player.sendSystemMessage(refusal.get());
        }
        return EventResult.interruptFalse();
    }

    private static Optional<Component> tableRefusal(@Nullable RewardTable table, Level level, String key) {
        if (table == null) {
            return Optional.empty();
        }
        return tableRefusal(table, level, key, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static Optional<Component> tableRefusal(
            RewardTable table, Level level, String key, Set<RewardTable> visited) {
        if (!visited.add(table)) {
            return Optional.empty();
        }
        for (WeightedReward weighted : table.getWeightedRewards()) {
            Reward reward = weighted.getReward();
            Optional<Component> refusal = Optional.empty();
            if (reward instanceof ItemReward item) {
                refusal = itemRefusal(item.getItem(), level, key);
            } else if (reward instanceof RandomReward random && random.getTable() != null) {
                refusal = tableRefusal(random.getTable(), level, key, visited);
            }
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }

    private static Optional<Component> itemRefusal(ItemStack stack, @Nullable Level level, String key) {
        Optional<Era> belongs = level == null ? ItemEraResolver.resolve(stack) : EraSync.itemEra(stack, level);
        if (belongs.isEmpty()) {
            return Optional.empty();
        }
        if (level != null) {
            Optional<Era> here = EraSync.eraOf(level);
            if (here.isEmpty() || TimeVaultEras.visibleIn(belongs.get(), here.get())) {
                return Optional.empty();
            }
        }
        return Optional.of(Component.translatable(
                        key,
                        stack.getHoverName(),
                        Component.translatable(belongs.get().nameKey()))
                .withStyle(ChatFormatting.RED));
    }
}
