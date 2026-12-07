package dev.ftb.mods.ftbcontinuum2companion.compat.hnn;

import dev.shadowsoffire.hostilenetworks.Hostile;
import dev.shadowsoffire.hostilenetworks.data.DataModel;
import dev.shadowsoffire.hostilenetworks.data.ModelTier;
import dev.shadowsoffire.hostilenetworks.data.ModelTierRegistry;
import dev.shadowsoffire.hostilenetworks.item.DataModelItem;
import net.minecraft.world.item.ItemStack;

public class DataCenterRecipe {

    public final ItemStack input;
    public final ItemStack output;

    public DataCenterRecipe(DataModel model, int idx) {
        this.input = new ItemStack(Hostile.Items.DATA_MODEL);
        DataModelItem.setStoredModel(this.input, model);

        ModelTier selfAware = ModelTierRegistry.getMaxTier();
        DataModelItem.setData(this.input, model.getRequiredData(selfAware));

        this.output = model.fabDrops().get(idx);
    }
}
