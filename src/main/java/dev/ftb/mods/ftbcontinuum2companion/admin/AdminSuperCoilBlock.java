package dev.ftb.mods.ftbcontinuum2companion.admin;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AdminSuperCoilBlock extends BaseEntityBlock {
    public static final MapCodec<AdminSuperCoilBlock> CODEC = simpleCodec(AdminSuperCoilBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminSuperCoilBlock.class);

    private static final VoxelShape SHAPE_DOWN = Block.box(5, 0, 5, 11, 1.5, 11);
    private static final VoxelShape SHAPE_UP = Block.box(5, 14.5, 5, 11, 16, 11);
    private static final VoxelShape SHAPE_NORTH = Block.box(5, 5, 0, 11, 11, 1.5);
    private static final VoxelShape SHAPE_SOUTH = Block.box(5, 5, 14.5, 11, 11, 16);
    private static final VoxelShape SHAPE_WEST = Block.box(0, 5, 5, 1.5, 11, 11);
    private static final VoxelShape SHAPE_EAST = Block.box(14.5, 5, 5, 16, 11, 11);

    public AdminSuperCoilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case UP -> SHAPE_UP;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_DOWN;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) {
            return;
        }
        if (!(placer instanceof ServerPlayer player) || !player.hasPermissions(2)) {
            level.removeBlock(pos, false);
            LOGGER.warn(
                    "[admin_super_coil] removed non-operator placement at {} by {}",
                    pos,
                    placer == null ? "unknown" : placer.getName().getString());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!player.hasPermissions(2)) {
            return InteractionResult.PASS;
        }
        if (!(level.getBlockEntity(pos) instanceof AdminSuperCoilBlockEntity coil)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (containerId, inventory, menuPlayer) ->
                                    new AdminSuperCoilMenu(containerId, inventory, pos, coil.getRate()),
                            Component.translatable(getDescriptionId())),
                    buf -> {
                        buf.writeBlockPos(pos);
                        buf.writeInt(coil.getRate());
                    });
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AdminSuperCoilBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, AdminSuperCoil.BLOCK_ENTITY.get(), AdminSuperCoilBlockEntity::serverTick);
    }
}
