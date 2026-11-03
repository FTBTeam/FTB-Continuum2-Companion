package dev.ftb.mods.ftbcontinuum2companion.dino;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.worldgen.DimensionMarkers;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

public class BoneWhistleItem extends Item {
    public BoneWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.success(stack);
        }
        if (!CompanionConfig.boneWhistleDimensions()
                .contains(level.dimension().location().toString())) {
            serverPlayer.displayClientMessage(
                    Component.translatable("continuum2.bone_whistle.wrong_dimension")
                            .withStyle(ChatFormatting.RED),
                    true);
            return InteractionResultHolder.fail(stack);
        }

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                DinoSounds.BONE_WHISTLE.get(),
                SoundSource.PLAYERS,
                1.0F,
                0.9F + level.random.nextFloat() * 0.2F);
        level.gameEvent(GameEvent.INSTRUMENT_PLAY, player.position(), GameEvent.Context.of(player));
        player.getCooldowns().addCooldown(this, CompanionConfig.boneWhistleCooldown());

        BoneWhistleCalls.Result result = BoneWhistleCalls.call(serverLevel, serverPlayer);
        Component message;
        if (result.called() > 0) {
            message = Component.translatable("continuum2.bone_whistle.called", result.called())
                    .withStyle(ChatFormatting.GREEN);
        } else if (result.noRoom() > 0) {
            message = Component.translatable("continuum2.bone_whistle.no_room").withStyle(ChatFormatting.RED);
        } else {
            message = Component.translatable("continuum2.bone_whistle.none").withStyle(ChatFormatting.GRAY);
        }
        serverPlayer.displayClientMessage(message, true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(
                Component.translatable("item.continuum2.bone_whistle.tooltip").withStyle(ChatFormatting.GRAY));
        List<? extends String> dimensions = CompanionConfig.boneWhistleDimensions();
        Component where = dimensions.isEmpty()
                ? Component.translatable("item.continuum2.bone_whistle.tooltip.dimension_none")
                : Component.translatable(
                        "item.continuum2.bone_whistle.tooltip.dimension",
                        ComponentUtils.formatList(
                                dimensions, id -> DimensionMarkers.dimensionName(ResourceLocation.parse(id))));
        tooltip.add(where.copy().withStyle(ChatFormatting.DARK_GRAY));
    }
}
