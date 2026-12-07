package dev.ftb.mods.ftbcontinuum2companion.tori;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class MeteoricLodeJadePlugin implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PROVIDER, MeteoricLodeBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, MeteoricLodeBlock.class);
    }

    private static final class Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("continuum2", "meteoric_lode");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof MeteoricLodeBlockEntity lode
                    && accessor.getLevel() instanceof ServerLevel level) {
                data.putInt("Charge", lode.charge());
                lode.recipe(level)
                        .ifPresent(holder -> data.putString(
                                "Meteor",
                                Component.Serializer.toJson(holder.value().name(), level.registryAccess())));
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains("Meteor")) {
                Component name = Component.Serializer.fromJson(
                        data.getString("Meteor"), accessor.getLevel().registryAccess());
                if (name != null) {
                    tooltip.add(Component.translatable("jade.continuum2.meteoric_lode.meteor", name));
                }
            }
            if (data.contains("Charge")) {
                tooltip.add(Component.translatable("jade.continuum2.meteoric_lode.charge", data.getInt("Charge")));
            }
        }
    }
}
