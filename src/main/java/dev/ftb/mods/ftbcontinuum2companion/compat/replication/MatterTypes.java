package dev.ftb.mods.ftbcontinuum2companion.compat.replication;

import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.api.IMatterType;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.function.Supplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MatterTypes {
    private static final DeferredRegister<IMatterType> MATTER_TYPES =
            DeferredRegister.create(ReplicationRegistry.MATTER_TYPES_KEY, CompanionRegistries.NAMESPACE);

    public static final DeferredHolder<IMatterType, IMatterType> PARADOX = MATTER_TYPES.register(
            "paradox", () -> new Type("paradox", () -> new float[] {0.85F, 0.25F, 0.95F, 1.0F}, 64));

    public static final DeferredHolder<IMatterType, IMatterType> REFRACTORY = MATTER_TYPES.register(
            "refractory", () -> new Type("refractory", () -> new float[] {1.0F, 0.52F, 0.16F, 1.0F}, 32));

    private MatterTypes() {}

    public static void init(IEventBus modBus) {
        MATTER_TYPES.register(modBus);
    }

    private record Type(String name, Supplier<float[]> color, int max) implements IMatterType {
        @Override
        public String getName() {
            return name;
        }

        @Override
        public Supplier<float[]> getColor() {
            return color;
        }

        @Override
        public int getMax() {
            return max;
        }
    }
}
