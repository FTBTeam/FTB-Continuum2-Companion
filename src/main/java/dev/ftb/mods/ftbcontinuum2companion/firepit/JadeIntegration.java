package dev.ftb.mods.ftbcontinuum2companion.firepit;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElementHelper;

@WailaPlugin
public final class JadeIntegration implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PROVIDER, FirepitBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, FirepitBlock.class);
    }

    private static final class Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("continuum2", "firepit");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof FirepitBlockEntity firepit) {
                firepit.writeJadeData(data);
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.getBoolean("Running")) {
                tooltip.add(Component.translatable("jade.continuum2.firepit.idle"));
                return;
            }
            IElementHelper helper = IElementHelper.get();
            int duration = data.getInt("Duration");
            int elapsed = Math.min(data.getInt("Elapsed"), duration);
            float remaining = duration > 0 ? 1.0F - (float) elapsed / duration : 0.0F;
            ListTag pairs = data.getList("Pairs", Tag.TAG_COMPOUND);
            for (int index = 0; index < pairs.size(); index++) {
                CompoundTag pair = pairs.getCompound(index);
                int count = pair.getInt("Count");
                tooltip.add(helper.item(stack(pair.getString("In"), count)));
                tooltip.append(helper.spacer(4, 0));
                tooltip.append(new FlameProgressElement(remaining).translate(new Vec2(0, 1)));
                tooltip.append(helper.spacer(4, 0));
                tooltip.append(helper.item(stack(pair.getString("Out"), count)));
            }
            if (pairs.isEmpty()) tooltip.add(new FlameProgressElement(remaining));
            tooltip.add(Component.translatable(
                    "jade.continuum2.firepit.time", seconds(duration - elapsed), seconds(duration)));
            tooltip.add(Component.translatable(
                    "jade.continuum2.firepit.chamber",
                    data.getInt("Width"),
                    data.getInt("Depth"),
                    data.getInt("Height"),
                    data.getInt("Occupied")));
        }

        private static ItemStack stack(String id, int count) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            Item item = key == null ? null : BuiltInRegistries.ITEM.get(key);
            return item == null ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
        }

        private static String seconds(int ticks) {
            return String.valueOf(Math.max(0, (ticks + 19) / 20));
        }
    }
}
