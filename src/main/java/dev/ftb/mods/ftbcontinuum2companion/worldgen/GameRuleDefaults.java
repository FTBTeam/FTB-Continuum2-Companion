package dev.ftb.mods.ftbcontinuum2companion.worldgen;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;

import net.minecraft.world.level.GameRules;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GameRuleDefaults {
    private static final Logger LOGGER = LoggerFactory.getLogger(GameRuleDefaults.class);

    private GameRuleDefaults() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(GameRuleDefaults::onServerAboutToStart);
    }

    private static void onServerAboutToStart(ServerAboutToStartEvent event) {
        int radius = CompanionConfig.spawnChunkRadius();
        if (radius < 0) {
            return;
        }
        GameRules rules = event.getServer().getWorldData().getGameRules();
        GameRules.IntegerValue rule = rules.getRule(GameRules.RULE_SPAWN_CHUNK_RADIUS);
        if (rule.get() == radius) {
            return;
        }
        LOGGER.info("Setting spawnChunkRadius from {} to {} before the level loads", rule.get(), radius);
        rule.set(radius, null);
    }
}
