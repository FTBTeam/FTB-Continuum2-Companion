package dev.ftb.mods.ftbcontinuum2companion.compat.gtceu;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.Nullable;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;

import net.minecraft.world.level.Level;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GtEnderChannels {
    private static final String PUBLIC_OWNER = "public";

    private static final Logger LOGGER = LoggerFactory.getLogger(GtEnderChannels.class);
    private static final Map<Class<?>, Field> HOLDER_FIELDS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, Method> LEVEL_METHODS = new ConcurrentHashMap<>();
    private static final AtomicBoolean BROKEN = new AtomicBoolean();

    private GtEnderChannels() {
    }

    @Nullable
    public static UUID scopeOwner(Object cover, @Nullable UUID owner) {
        if (!CompanionConfig.gtceuEnderEraGate() || BROKEN.get()) {
            return owner;
        }
        Level level = levelOf(cover);
        if (level == null || level.isClientSide()) {
            return owner;
        }
        String era = EraChecks.eraOrUnanchored(level);
        String ownerPart = owner == null ? PUBLIC_OWNER : owner.toString();
        String seed = "continuum2:ender/" + ownerPart + "@" + era;
        return UUID.nameUUIDFromBytes(seed.getBytes(StandardCharsets.UTF_8));
    }

    @Nullable
    private static Level levelOf(Object cover) {
        try {
            Field holderField = HOLDER_FIELDS.computeIfAbsent(cover.getClass(), type -> {
                try {
                    return type.getField("coverHolder");
                } catch (NoSuchFieldException e) {
                    throw new IllegalStateException(e);
                }
            });
            Object holder = holderField.get(cover);
            if (holder == null) {
                return null;
            }
            Method levelMethod = LEVEL_METHODS.computeIfAbsent(holder.getClass(), type -> {
                try {
                    return type.getMethod("getLevel");
                } catch (NoSuchMethodException e) {
                    throw new IllegalStateException(e);
                }
            });
            Object level = levelMethod.invoke(holder);
            return level instanceof Level l ? l : null;
        } catch (IllegalStateException e) {
            if (BROKEN.compareAndSet(false, true)) {
                LOGGER.error("[era] cannot read the level behind a GTCEu ender cover, leaving its channels unscoped", e);
            }
            return null;
        } catch (Exception e) {
            LOGGER.debug("[era] transient failure reading the level behind a GTCEu ender cover", e);
            return null;
        }
    }
}
