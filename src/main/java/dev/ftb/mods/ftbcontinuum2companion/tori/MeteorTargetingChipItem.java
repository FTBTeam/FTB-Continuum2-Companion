package dev.ftb.mods.ftbcontinuum2companion.tori;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

public class MeteorTargetingChipItem extends Item {
    public MeteorTargetingChipItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)
                || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        String era = EraChecks.eraOf(level);
        if (!CompanionConfig.toriTargetEras().contains(era)) {
            player.displayClientMessage(
                    Component.translatable("continuum2.tori.chip.wrong_era").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        BlockPos pos = context.getClickedPos();
        Optional<Component> blocked =
                MeteorClaims.blockedBy(level, pos, CompanionConfig.toriMaxRadius(), player.getUUID());
        if (blocked.isPresent()) {
            player.displayClientMessage(blocked.get().copy().withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        context.getItemInHand().set(Tori.METEOR_TARGET.get(), new MeteorTarget(level.dimension(), pos));
        player.displayClientMessage(
                Component.translatable(
                                "continuum2.tori.chip.marked",
                                pos.getX(),
                                pos.getY(),
                                pos.getZ(),
                                level.dimension().location().toString())
                        .withStyle(ChatFormatting.AQUA),
                true);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(Tori.METEOR_TARGET.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        MeteorTarget target = stack.get(Tori.METEOR_TARGET.get());
        if (target == null) {
            tooltip.add(Component.translatable("continuum2.tori.chip.blank").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable(
                        "continuum2.tori.chip.target",
                        target.pos().getX(),
                        target.pos().getY(),
                        target.pos().getZ())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal(target.dimension().location().toString()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
