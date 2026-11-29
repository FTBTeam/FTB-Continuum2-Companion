package dev.ftb.mods.ftbcontinuum2companion.endgame;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class ParadoxResonatorItem extends Item {
    private static final ResourceLocation ATTUNEMENT_ADVANCEMENT =
            ResourceLocation.fromNamespaceAndPath("ftb", "lore/attunement");
    private static final String ATTUNEMENT_CRITERION = "attuned";

    public ParadoxResonatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!EdgeOfTime.isTardisInterior(level)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(
                        Component.translatable("continuum2.paradox_resonator.not_tardis")
                                .withStyle(ChatFormatting.YELLOW),
                        true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel server) {
            if (!EdgeOfTime.attune(server.getServer(), level.dimension())) {
                player.displayClientMessage(
                        Component.translatable("continuum2.paradox_resonator.already")
                                .withStyle(ChatFormatting.YELLOW),
                        true);
                return InteractionResultHolder.fail(stack);
            }
            stack.consume(1, player);
            server.playSound(
                    null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.8F, 0.7F);
            server.playSound(
                    null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 0.5F);
            player.sendSystemMessage(Component.translatable("continuum2.paradox_resonator.attuned")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            if (player instanceof ServerPlayer serverPlayer) {
                AdvancementHolder attunement =
                        server.getServer().getAdvancements().get(ATTUNEMENT_ADVANCEMENT);
                if (attunement != null) {
                    serverPlayer.getAdvancements().award(attunement, ATTUNEMENT_CRITERION);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EndgameContent.describe(this, tooltip);
    }
}
