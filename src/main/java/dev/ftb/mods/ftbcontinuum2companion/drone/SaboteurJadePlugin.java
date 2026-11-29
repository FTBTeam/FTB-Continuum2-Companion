package dev.ftb.mods.ftbcontinuum2companion.drone;

import aztech.modern_industrialization.machines.MachineBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin
public final class SaboteurJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("continuum2", "saboteur");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new Provider(), MachineBlock.class);
    }

    private static String time(long ticks) {
        long seconds = ticks / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private static final class Provider implements IBlockComponentProvider {
        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockPos pos = accessor.getPosition();
            long now = accessor.getLevel().getGameTime();
            Long infected = dev.ftb.mods.ftbcontinuum2companion.virus.VirusSync.clientInfected()
                    .get(pos.asLong());
            if (infected != null && infected > now) {
                tooltip.add(Component.translatable("jade.continuum2.virus", time(infected - now))
                        .withStyle(ChatFormatting.GREEN));
            } else {
                Long immune = dev.ftb.mods.ftbcontinuum2companion.virus.VirusSync.clientImmune()
                        .get(pos.asLong());
                if (immune != null && immune > now) {
                    tooltip.add(Component.translatable("jade.continuum2.virus_immune", time(immune - now))
                            .withStyle(ChatFormatting.AQUA));
                }
            }
            for (SaboteurEntity drone :
                    accessor.getLevel().getEntitiesOfClass(SaboteurEntity.class, new AABB(pos).inflate(1.5))) {
                if (drone.droneState() == AbstractDrone.State.ATTACHED
                        && drone.targetPos().map(pos::equals).orElse(false)) {
                    tooltip.add(Component.translatable(
                                    "jade.continuum2.saboteur_attached",
                                    Component.translatable("jade.continuum2.saboteur_effect."
                                            + drone.effect().key()))
                            .withStyle(drone.isHacked() ? ChatFormatting.AQUA : ChatFormatting.RED));
                    return;
                }
            }
        }
    }
}
