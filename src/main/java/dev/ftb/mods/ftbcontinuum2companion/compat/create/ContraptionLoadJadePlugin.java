package dev.ftb.mods.ftbcontinuum2companion.compat.create;

import com.simibubi.create.content.contraptions.bearing.BearingBlock;
import com.simibubi.create.content.contraptions.elevator.ElevatorPulleyBlock;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlock;
import com.simibubi.create.content.contraptions.pulley.PulleyBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.gantry.GantryShaftBlock;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin("create")
public final class ContraptionLoadJadePlugin implements IWailaPlugin {
    private static final Provider PROVIDER = new Provider();
    private static final List<Class<? extends Block>> MOVERS = List.of(
            BearingBlock.class,
            MechanicalPistonBlock.class,
            PulleyBlock.class,
            ElevatorPulleyBlock.class,
            GantryShaftBlock.class);

    @Override
    public void register(IWailaCommonRegistration registration) {
        for (Class<? extends Block> mover : MOVERS) {
            registration.registerBlockDataProvider(PROVIDER, mover);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        for (Class<? extends Block> mover : MOVERS) {
            registration.registerBlockComponent(PROVIDER, mover);
        }
    }

    private static final class Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        @Override
        public ResourceLocation getUid() {
            return ResourceLocation.fromNamespaceAndPath("continuum2", "contraption_load");
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getBlockEntity() instanceof KineticBlockEntity mover)) {
                return;
            }
            ContraptionLoad.Holder holder = (ContraptionLoad.Holder) mover;
            if (holder.continuum2$carriedTools() <= 0) {
                return;
            }
            data.putInt("ContraptionTools", holder.continuum2$carriedTools());
            data.putFloat("ContraptionImpact", holder.continuum2$carriedImpact());
            data.putFloat("ContraptionSpeed", Math.abs(mover.getTheoreticalSpeed()));
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            int tools = data.getInt("ContraptionTools");
            if (tools <= 0) {
                return;
            }
            float impact = data.getFloat("ContraptionImpact");
            float speed = data.getFloat("ContraptionSpeed");
            tooltip.add(Component.translatable("jade.continuum2.contraption_load.tools", tools));
            tooltip.add(Component.translatable(
                    "jade.continuum2.contraption_load.stress", whole(impact * speed), whole(speed), whole(impact)));
        }

        private static String whole(float value) {
            return String.format(Locale.ROOT, "%,d", Math.round(value));
        }
    }
}
