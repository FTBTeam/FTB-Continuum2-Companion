package dev.ftb.mods.ftbcontinuum2companion.compat.replication;

import com.buuz135.replication.api.IMatterType;
import com.buuz135.replication.calculation.MatterCompound;
import com.buuz135.replication.calculation.MatterValue;
import com.buuz135.replication.calculation.ReplicationCalculation;
import dev.ftb.mods.ftbcontinuum2companion.paradox.ParadoxItems;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;

public final class ParadoxMatter {
    private ParadoxMatter() {}

    public static void init(IEventBus modBus) {
        MatterTypes.init(modBus);
    }

    public static boolean isParadox(IMatterType type) {
        return MatterTypes.PARADOX.isBound() && type == MatterTypes.PARADOX.get();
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
}
