package dev.ftb.mods.ftbcontinuum2companion.fluidlink;

import com.mojang.serialization.MapCodec;
import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

public class FluidLinkBlock extends BaseEntityBlock {
    public static final MapCodec<FluidLinkBlock> CODEC = simpleCodec(FluidLinkBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<DyeColor> CHANNEL = EnumProperty.create("channel", DyeColor.class);

    private static final TagKey<Item> WRENCHES =
            ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "tools/wrench"));

    public FluidLinkBlock(Properties properties) {
        super(properties);
        registerDefaultState(
                stateDefinition.any().setValue(FACING, Direction.UP).setValue(CHANNEL, DyeColor.WHITE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CHANNEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    public static DyeColor channelOf(ItemStack stack) {
        DyeColor channel = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                .get(CHANNEL);
        return channel == null ? DyeColor.WHITE : channel;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidLinkBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(type, FluidLink.BLOCK_ENTITY.get(), FluidLinkBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide
                && placer instanceof ServerPlayer player
                && level.getBlockEntity(pos) instanceof FluidLinkBlockEntity link) {
            link.setOwner(ownerFor(player));
        }
    }

    private static UUID ownerFor(ServerPlayer player) {
        if (FTBTeamsAPI.api().isManagerLoaded()) {
            return FTBTeamsAPI.api()
                    .getManager()
                    .getTeamForPlayer(player)
                    .map(Team::getId)
                    .orElse(player.getUUID());
        }
        return player.getUUID();
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit) {
        if (stack.is(WRENCHES)) {
            if (!level.isClientSide) {
                useWrench(state, level, pos, player, hit.getDirection());
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(stack.getItem() instanceof DyeItem dye)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FluidLinkBlockEntity link) {
            link.setChannel(dye.getDyeColor());
            player.displayClientMessage(
                    Component.translatable("continuum2.fluid_link.channel_set", channelName(dye.getDyeColor())), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void useWrench(BlockState state, Level level, BlockPos pos, Player player, Direction face) {
        if (player.isShiftKeyDown()) {
            ItemStack drop = new ItemStack(FluidLink.ITEM.get());
            drop.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(CHANNEL, state.getValue(CHANNEL)));
            level.removeBlock(pos, false);
            if (!player.getInventory().add(drop)) {
                player.drop(drop, false);
            }
            return;
        }
        if (state.getValue(FACING) != face) {
            level.setBlock(pos, state.setValue(FACING, face), Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FluidLinkBlockEntity link) {
            player.displayClientMessage(status(link), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static Component status(FluidLinkBlockEntity link) {
        Component channel = channelName(link.channel());
        if (!link.works()) {
            return Component.translatable("continuum2.fluid_link.inactive", channel)
                    .withStyle(ChatFormatting.RED);
        }
        FluidTank tank = link.tank();
        if (tank == null || tank.isEmpty()) {
            return Component.translatable("continuum2.fluid_link.empty", channel);
        }
        return Component.translatable(
                "continuum2.fluid_link.holds",
                channel,
                String.format("%,d", tank.getFluidAmount()),
                String.format("%,d", tank.getCapacity()),
                tank.getFluid().getHoverName());
    }

    private static Component channelName(DyeColor color) {
        return Component.translatable("color.minecraft." + color.getName());
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("continuum2.fluid_link.tooltip.current", channelName(channelOf(stack)))
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(
                Component.translatable("continuum2.fluid_link.tooltip.share").withStyle(ChatFormatting.GRAY));
        tooltip.add(
                Component.translatable("continuum2.fluid_link.tooltip.channel").withStyle(ChatFormatting.GRAY));
        tooltip.add(
                Component.translatable("continuum2.fluid_link.tooltip.fluids").withStyle(ChatFormatting.GRAY));
    }
}
