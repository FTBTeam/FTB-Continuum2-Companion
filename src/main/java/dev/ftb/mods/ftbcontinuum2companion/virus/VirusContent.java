package dev.ftb.mods.ftbcontinuum2companion.virus;

import dev.ftb.mods.ftbcontinuum2companion.CompanionRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;

public final class VirusContent {
    public static final DeferredItem<Item> ANTIVIRUS = CompanionRegistries.ITEMS.register(
            "antivirus_solution", () -> new AntivirusItem(new Item.Properties().stacksTo(16)));

    private VirusContent() {}

    static void init(IEventBus modBus) {
        modBus.addListener(VirusContent::buildCreativeTabs);
    }

    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ANTIVIRUS);
        }
    }

    static final class AntivirusItem extends Item {
        AntivirusItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResult useOn(UseOnContext context) {
            BlockPos pos = context.getClickedPos();
            if (!MachineVirus.isMachine(context.getLevel().getBlockEntity(pos))) {
                return InteractionResult.PASS;
            }
            if (context.getLevel() instanceof ServerLevel level) {
                boolean was = MachineVirus.cure(level, pos);
                level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0F, 1.3F);
                level.sendParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        pos.getX() + 0.5,
                        pos.getY() + 0.8,
                        pos.getZ() + 0.5,
                        12,
                        0.4,
                        0.4,
                        0.4,
                        0.0);
                context.getItemInHand().consume(1, context.getPlayer());
                if (context.getPlayer() != null) {
                    context.getPlayer()
                            .displayClientMessage(
                                    Component.translatable(
                                                    was
                                                            ? "message.continuum2.virus.cured"
                                                            : "message.continuum2.virus.protected")
                                            .withStyle(ChatFormatting.GREEN),
                                    true);
                }
            }
            return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
        }

        @Override
        public void appendHoverText(
                ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.continuum2.antivirus_solution.tooltip")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
