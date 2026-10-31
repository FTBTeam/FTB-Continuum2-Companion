package dev.ftb.mods.ftbcontinuum2companion.compat.create;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.annotation.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KineticTiers {
    private static final Logger LOGGER = LoggerFactory.getLogger(KineticTiers.class);
    private static final AtomicBoolean REPORTED = new AtomicBoolean();
    private static final String COUPLER_CLASS = "com.breakinblocks.miei.stress.create.KineticCouplerBlockEntity";
    private static final List<String> PARTS = List.of("shaft", "cogwheel", "large_cogwheel");

    public record Rating(String name, int maxSU, int maxRPM) {
        public List<String> parts() {
            List<String> ids = new ArrayList<>();
            for (String part : PARTS) {
                ids.add("createtiers:" + part + "_" + name);
            }
            return ids;
        }
    }

    private static volatile boolean resolved;
    private static volatile Reflection reflection;

    private record Reflection(
            Class<?> tiered,
            Method getTier,
            Method allTiers,
            Method name,
            Method maxSU,
            Method maxRPM,
            @Nullable Class<?> coupler,
            Method theoreticalSpeed) {}

    private KineticTiers() {}

    public static boolean available() {
        return resolve() != null;
    }

    public static List<Rating> ratings() {
        Reflection r = resolve();
        if (r == null) {
            return List.of();
        }
        try {
            List<Rating> out = new ArrayList<>();
            for (Object tier : (Collection<?>) r.allTiers().invoke(null)) {
                out.add(rating(r, tier));
            }
            return out;
        } catch (Exception e) {
            report(e);
            return List.of();
        }
    }

    @Nullable
    public static Float couplerCap(Map<?, ?> members, float capacity) {
        Reflection r = resolve();
        if (r == null || r.coupler() == null) {
            return null;
        }
        try {
            boolean coupler = false;
            float speed = 0;
            for (Object member : members.keySet()) {
                if (r.tiered().isInstance(member) && r.getTier().invoke(member) != null) {
                    return null;
                }
                if (r.coupler().isInstance(member)) {
                    coupler = true;
                }
                if (r.theoreticalSpeed().getDeclaringClass().isInstance(member)) {
                    speed = Math.max(
                            speed, Math.abs((Float) r.theoreticalSpeed().invoke(member)));
                }
            }
            if (!coupler) {
                return null;
            }
            Rating lowest = null;
            for (Rating rating : ratings()) {
                if (lowest == null || rating.maxSU() < lowest.maxSU()) {
                    lowest = rating;
                }
            }
            if (lowest == null) {
                return null;
            }
            if (speed > lowest.maxRPM()) {
                return 0F;
            }
            return Math.min(capacity, (float) lowest.maxSU());
        } catch (Exception e) {
            report(e);
            return null;
        }
    }

    private static Rating rating(Reflection r, Object tier) throws Exception {
        return new Rating((String) r.name().invoke(tier), (Integer) r.maxSU().invoke(tier), (Integer)
                r.maxRPM().invoke(tier));
    }

    @Nullable
    private static Reflection resolve() {
        if (resolved) {
            return reflection;
        }
        synchronized (KineticTiers.class) {
            if (!resolved) {
                try {
                    Class<?> tiered = Class.forName("com.createtiers.api.ITieredBlockEntity");
                    Class<?> registry = Class.forName("com.createtiers.api.TierRegistry");
                    Class<?> tier = Class.forName("com.createtiers.api.Tier");
                    Class<?> kinetic = Class.forName("com.simibubi.create.content.kinetics.base.KineticBlockEntity");
                    Class<?> coupler = null;
                    try {
                        coupler = Class.forName(COUPLER_CLASS);
                    } catch (ClassNotFoundException ignored) {
                    }
                    reflection = new Reflection(
                            tiered,
                            tiered.getMethod("getTier"),
                            registry.getMethod("getAllTiers"),
                            tier.getMethod("getName"),
                            tier.getMethod("getMaxSU"),
                            tier.getMethod("getMaxRPM"),
                            coupler,
                            kinetic.getMethod("getTheoreticalSpeed"));
                } catch (ClassNotFoundException e) {
                    reflection = null;
                } catch (Exception e) {
                    report(e);
                    reflection = null;
                }
                resolved = true;
            }
        }
        return reflection;
    }

    private static void report(Exception e) {
        if (REPORTED.compareAndSet(false, true)) {
            LOGGER.warn("[kinetics] cannot read Create Tiers, leaving stress limits to it alone", e);
        }
    }
}
