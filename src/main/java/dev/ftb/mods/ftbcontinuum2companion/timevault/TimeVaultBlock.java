package dev.ftb.mods.ftbcontinuum2companion.timevault;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TeamLookup;
import dev.ftb.mods.ftbcontinuum2companion.timevault.data.TimeVaultStorage;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.Era;
import dev.ftb.mods.ftbcontinuum2companion.timevault.era.TimeVaultEras;
import dev.ftb.mods.ftbcontinuum2companion.timevault.menu.TimeVaultMenu;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

public class TimeVaultBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public static final MapCodec<TimeVaultBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    ExtraCodecs.intRange(1, 7).fieldOf("tier").forGetter(block -> block.tier.number()),
                    propertiesCodec())
            .apply(
                    instance,
                    (tierNumber, properties) -> new TimeVaultBlock(TimeVaultTier.byNumber(tierNumber), properties)));

    private final TimeVaultTier tier;

    public TimeVaultBlock(TimeVaultTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public TimeVaultTier tier() {
        return tier;
    }

    public static void playVaultSound(Level level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.6F, 1.0F);
    }

    @Override
    protected MapCodec<TimeVaultBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(
            Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide
                && placer instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(pos) instanceof TimeVaultBlockEntity vault) {
            vault.setPlacer(serverPlayer.getUUID());
        }
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TimeVaultBlockEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !tier.allowsAutomation()) {
            return null;
        }
        return createTickerHelper(type, TimeVault.TIME_VAULT_BLOCK_ENTITY.get(), TimeVaultBlockEntity::serverTick);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return tier.allowsAutomation();
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!tier.allowsAutomation()) {
            return 0;
        }
        return level.getBlockEntity(pos) instanceof TimeVaultBlockEntity vault ? vault.analogSignal() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }
        Optional<Team> team = TeamLookup.teamFor(serverPlayer);
        if (team.isEmpty()) {
            serverPlayer.displayClientMessage(Component.translatable("continuum2.time_vault.no_team"), true);
            playVaultSound(level, pos, TimeVaultSounds.DENIED.get());
            return InteractionResult.CONSUME;
        }
        TimeVaultStorage storage = TimeVaultStorage.get(serverPlayer.server);
        if (storage.isSealed()) {
            serverPlayer.displayClientMessage(Component.translatable("continuum2.time_vault.sealed"), true);
            playVaultSound(level, pos, TimeVaultSounds.DENIED.get());
            return InteractionResult.CONSUME;
        }
        Component teamName = team.get().getName();
        String eraId = TimeVaultEras.eraFor(level).map(Era::id).orElse(null);
        if (eraId == null) {
            serverPlayer.displayClientMessage(Component.translatable("continuum2.time_vault.unanchored"), true);
        }
        serverPlayer.openMenu(
                new MenuProvider() {
                    @Override
                    public Component getDisplayName() {
                        return Component.translatable(getDescriptionId());
                    }

                    @Override
                    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player p) {
                        return TimeVaultMenu.server(
                                containerId,
                                inventory,
                                serverPlayer.server,
                                team.get().getId(),
                                tier,
                                teamName,
                                eraId,
                                ContainerLevelAccess.create(level, pos));
                    }
                },
                buf -> TimeVaultMenu.writeOpenPayload(buf, tier, teamName, eraId));
        playVaultSound(level, pos, eraId == null ? TimeVaultSounds.DENIED.get() : TimeVaultSounds.OPEN.get());
        return InteractionResult.CONSUME;
    }
}
