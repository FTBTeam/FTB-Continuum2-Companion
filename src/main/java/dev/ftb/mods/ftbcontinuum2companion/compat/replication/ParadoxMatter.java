package dev.ftb.mods.ftbcontinuum2companion.compat.replication;

import com.buuz135.replication.ReplicationRegistry;
import com.buuz135.replication.api.IMatterType;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.calculation.ReplicationCalculation;
import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import dev.ftb.mods.ftbcontinuum2companion.paradox.ParadoxItems;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ParadoxMatter {
    private static final DeferredRegister<IMatterType> MATTER_TYPES =
            DeferredRegister.create(ReplicationRegistry.MATTER_TYPES_KEY, CompanionRegistries.NAMESPACE);

    public static final DeferredHolder<IMatterType, IMatterType> PARADOX = MATTER_TYPES.register(
            "paradox", () -> new Type("paradox", () -> new float[] {0.85F, 0.25F, 0.95F, 1.0F}, 64));

    private ParadoxMatter() {}

    public static void init(IEventBus modBus) {
        MATTER_TYPES.register(modBus);
    }

    public static boolean isParadox(IMatterType type) {
        return PARADOX.isBound() && type == PARADOX.get();
    }

    public static boolean needsParadox(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        MatterCompound compound = ReplicationCalculation.getMatterCompound(stack);
        return compound != null && compound.getValues().keySet().stream().anyMatch(ParadoxMatter::isParadox);
    }

    @Nullable
    public static MatterCompound forDisintegration(ItemStack stack, @Nullable MatterCompound compound) {
        if (compound == null || stack.is(ParadoxItems.PARADOX_MATTER_SOURCES)) {
            return compound;
        }
        return withoutParadox(compound);
    }

    @Nullable
    public static MatterCompound withoutInherited(ItemStack stack, @Nullable MatterCompound compound) {
        if (compound == null || ReplicationCalculation.DEFAULT_MATTER_COMPOUND.containsKey(stack.getItem())) {
            return compound;
        }
        return withoutParadox(compound);
    }

    private static MatterCompound withoutParadox(MatterCompound compound) {
        if (compound.getValues().keySet().stream().noneMatch(ParadoxMatter::isParadox)) {
            return compound;
        }
        MatterCompound stripped = new MatterCompound();
        for (MatterValue value : compound.getValues().values()) {
            if (!isParadox(value.getMatter())) {
                stripped.add(new MatterValue(value.getMatter(), value.getAmount()));
            }
        }
        return stripped;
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
