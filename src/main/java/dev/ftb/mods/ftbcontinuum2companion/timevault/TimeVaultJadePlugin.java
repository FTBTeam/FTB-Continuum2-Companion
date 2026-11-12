package dev.ftb.mods.ftbcontinuum2companion.timevault;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class TimeVaultJadePlugin implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, TimeVaultBlock.class);
    }

    private static final class Provider implements IBlockComponentProvider {
        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("continuum2", "time_vault_frequency");
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockState state = accessor.getBlockState();
            if (!state.hasProperty(TimeVaultBlock.FREQUENCY)) {
                return;
            }
            tooltip.add(Component.translatable(
                    "jade.continuum2.time_vault.frequency",
                    state.getValue(TimeVaultBlock.FREQUENCY).displayName()));
        }
    }
}
