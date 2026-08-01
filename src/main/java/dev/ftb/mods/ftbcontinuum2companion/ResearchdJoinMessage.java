package dev.ftb.mods.ftbcontinuum2companion;

import net.neoforged.fml.ModList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ResearchdJoinMessage {
    private static final Logger LOGGER = LoggerFactory.getLogger(ResearchdJoinMessage.class);

    private ResearchdJoinMessage() {
    }

    public static void disable() {
        if (!ModList.get().isLoaded("researchd") || !CompanionConfig.disableResearchdJoinMessage()) {
            return;
        }
        try {
            Class.forName("com.portingdeadmods.researchd.ResearchdConfig$Client")
                .getField("showJoinMessage")
                .setBoolean(null, false);
        } catch (ReflectiveOperationException e) {
            LOGGER.warn("Could not disable researchd join message: {}", e.toString());
        }
    }
}
