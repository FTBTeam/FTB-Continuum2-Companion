package dev.ftb.mods.ftbcontinuum2companion.fluidlink;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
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
public final class FluidLinkJadePlugin implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(PROVIDER, FluidLinkBlock.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(PROVIDER, FluidLinkBlock.class);
    }

    public static String teamName(UUID owner) {
        return Provider.teamName(owner);
    }

    private static final class Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("continuum2", "fluid_link");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof FluidLinkBlockEntity link && link.owner() != null) {
                data.putString("Team", teamName(link.owner()));
            }
        }

        private static String teamName(UUID owner) {
            if (FTBTeamsAPI.api().isManagerLoaded()) {
                String name = FTBTeamsAPI.api()
                        .getManager()
                        .getTeamByID(owner)
                        .map(Team::getName)
                        .map(Component::getString)
                        .orElse("");
                if (!name.isEmpty()) {
                    return name;
                }
            }
            return owner.toString();
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockState state = accessor.getBlockState();
            if (state.hasProperty(FluidLinkBlock.CHANNEL)) {
                tooltip.add(Component.translatable(
                        "jade.continuum2.fluid_link.channel",
                        Component.translatable("color.minecraft."
                                        + state.getValue(FluidLinkBlock.CHANNEL).getName())
                                .withColor(
                                        state.getValue(FluidLinkBlock.CHANNEL).getTextColor())));
            }
            CompoundTag data = accessor.getServerData();
            if (data.contains("Team")) {
                tooltip.add(Component.translatable("jade.continuum2.fluid_link.team", data.getString("Team")));
            } else {
                tooltip.add(Component.translatable("jade.continuum2.fluid_link.no_team"));
            }
        }
    }
}
