package dev.ftb.mods.ftbcontinuum2companion.explore;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class ExplorerMapItem extends Item {
    private static final int SEARCH_RADIUS_CHUNKS = 100;
    private static final int MISS_COOLDOWN_TICKS = 100;

    private final TagKey<Structure> target;
    private final String name;

    public ExplorerMapItem(TagKey<Structure> target, String name, Properties properties) {
        super(properties);
        this.target = target;
        this.name = name;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(stack);
        }
        BlockPos found =
                serverLevel.findNearestMapStructure(target, player.blockPosition(), SEARCH_RADIUS_CHUNKS, false);
        if (found == null) {
            player.displayClientMessage(
                    Component.translatable("continuum2.explorer_map.none", Component.translatable(structureKey()))
                            .withStyle(ChatFormatting.RED),
                    true);
            player.getCooldowns().addCooldown(this, MISS_COOLDOWN_TICKS);
            return InteractionResultHolder.fail(stack);
        }
        ItemStack map = MapItem.create(serverLevel, found.getX(), found.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(serverLevel, map);
        MapItemSavedData.addTargetDecoration(map, found, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("item.continuum2." + name + ".filled"));
        level.playSound(
                null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS);
        stack.consume(1, player);
        if (stack.isEmpty()) {
            return InteractionResultHolder.success(map);
        }
        if (!player.getInventory().add(map)) {
            player.drop(map, false);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("continuum2.explorer_map.tooltip", Component.translatable(structureKey()))
                .withStyle(ChatFormatting.GRAY));
    }

    private String structureKey() {
        return "continuum2.explorer_map.structure." + name;
    }
}
