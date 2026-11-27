package dev.ftb.mods.ftbcontinuum2companion.compat.modernindustrialization;

import aztech.modern_industrialization.machines.MachineBlock;
import dev.ftb.mods.ftbcontinuum2companion.fluidlink.FluidLinkJadePlugin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin("modern_industrialization")
public final class FluidLinkHatchJadePlugin implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PROVIDER, FluidLinkHatch.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, MachineBlock.class);
    }

    private static final class Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("continuum2", "fluid_link_hatch");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof FluidLinkHatch hatch)) {
                return;
            }
            data.putString("LinkChannel", hatch.channel().getSerializedName());
            if (hatch.owner() != null) {
                data.putString("LinkTeam", FluidLinkJadePlugin.teamName(hatch.owner()));
            }
            data.putBoolean("LinkWorks", hatch.works());
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (!data.contains("LinkChannel")) {
                return;
            }
            DyeColor channel = DyeColor.byName(data.getString("LinkChannel"), DyeColor.WHITE);
            tooltip.add(Component.translatable(
                    "jade.continuum2.fluid_link.channel",
                    Component.translatable("color.minecraft." + channel.getName())
                            .withColor(channel.getTextColor())));
            if (data.contains("LinkTeam")) {
                tooltip.add(Component.translatable("jade.continuum2.fluid_link.team", data.getString("LinkTeam")));
            } else {
                tooltip.add(Component.translatable("jade.continuum2.fluid_link.no_team"));
            }
            if (!data.getBoolean("LinkWorks") && data.contains("LinkTeam")) {
                tooltip.add(Component.translatable("jade.continuum2.fluid_link.wrong_era"));
            }
        }
    }
}
