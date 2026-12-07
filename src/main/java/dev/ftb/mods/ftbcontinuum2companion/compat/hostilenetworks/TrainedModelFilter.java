package dev.ftb.mods.ftbcontinuum2companion.compat.hostilenetworks;

import dev.architectury.event.EventResult;
import dev.ftb.mods.ftbfiltersystem.api.event.CustomFilterEvent;
import dev.shadowsoffire.hostilenetworks.item.DataModelItem;
import net.minecraft.world.item.ItemStack;

public final class TrainedModelFilter {
    public static final String ID = "continuum2:trained_model";

    private TrainedModelFilter() {}

    public static void init() {
        CustomFilterEvent.MATCH_ITEM.register(TrainedModelFilter::match);
    }

    private static EventResult match(ItemStack stack, String id, String data) {
        if (!ID.equals(id)) {
            return EventResult.pass();
        }
        boolean trained = stack.getItem() instanceof DataModelItem
                && DataModelItem.getStoredModel(stack).isBound()
                && DataModelItem.getData(stack) > 0;
        return trained ? EventResult.interruptTrue() : EventResult.interruptFalse();
    }
}
