package dev.ftb.mods.ftbcontinuum2companion.tori;

import dev.ftb.mods.ftbcontinuum2companion.CompanionConfig;
import dev.ftb.mods.ftbcontinuum2companion.compat.EraChecks;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

public class ToriBlockEntity extends BlockEntity {
    private static final int CHRONON_RATE = 500;

    private final ItemStackHandler chip = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Tori.CHIP.get());
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ToriChronons.Link link = ToriChronons.create(() -> !isRemoved(), CompanionConfig.toriLinkRadius());

    private long euStored;
    private int chronons;
    private ToriStatus status = ToriStatus.IDLE;
    private ToriStatus synced = ToriStatus.IDLE;

    @Nullable
    private ResourceLocation selected;

    private int progress;

    @Nullable
    private MeteorTarget activeTarget;

    @Nullable
    private UUID operator;

    @Nullable
    private UUID strike;

    public ToriBlockEntity(BlockPos pos, BlockState state) {
        super(Tori.BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStackHandler chip() {
        return chip;
    }

    public long euStored() {
        return euStored;
    }

    public long euCapacity() {
        return CompanionConfig.toriEuBuffer();
    }

    public int chronons() {
        return chronons;
    }

    public ToriStatus status() {
        return status;
    }

    public int progress() {
        return progress;
    }

    public boolean linked() {
        return link.linked();
    }

    @Nullable
    public ResourceLocation selected() {
        return selected;
    }

    long receiveEu(long amount, boolean simulate) {
        long accepted = Math.max(0, Math.min(amount, euCapacity() - euStored));
        if (!simulate && accepted > 0) {
            euStored += accepted;
            setChanged();
        }
        return accepted;
    }

    public Optional<RecipeHolder<MeteorRecipe>> selectedRecipe() {
        if (level == null || selected == null) {
            return Optional.empty();
        }
        return Tori.meteors(level.getRecipeManager()).stream()
                .filter(holder -> holder.id().equals(selected))
                .findFirst();
    }

    void select(int index) {
        if (status.busy() || level == null) {
            return;
        }
        List<RecipeHolder<MeteorRecipe>> meteors = Tori.meteors(level.getRecipeManager());
        if (index < 0 || index >= meteors.size()) {
            return;
        }
        selected = meteors.get(index).id();
        if (status != ToriStatus.COMPLETE) {
            status = ToriStatus.IDLE;
        }
        setChanged();
    }

    void acknowledge() {
        if (!status.busy()) {
            status = ToriStatus.IDLE;
            setChanged();
        }
    }

    void redirect(ServerPlayer player) {
        if (status.busy() || status == ToriStatus.COMPLETE || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        status = check(serverLevel, player);
        if (status != ToriStatus.PROCESSING) {
            setChanged();
            return;
        }
        MeteorRecipe recipe = selectedRecipe().orElseThrow().value();
        chronons -= recipe.chronons();
        activeTarget = chip.getStackInSlot(0).get(Tori.METEOR_TARGET.get());
        operator = player.getUUID();
        progress = 0;
        setChanged();
    }

    private ToriStatus check(ServerLevel serverLevel, ServerPlayer player) {
        ItemStack stack = chip.getStackInSlot(0);
        if (stack.isEmpty()) {
            return ToriStatus.NO_CHIP;
        }
        MeteorTarget target = stack.get(Tori.METEOR_TARGET.get());
        if (target == null) {
            return ToriStatus.NO_TARGET;
        }
        Optional<RecipeHolder<MeteorRecipe>> recipe = selectedRecipe();
        if (recipe.isEmpty()) {
            return ToriStatus.NO_METEOR;
        }
        if (!Tori.accepts(recipe.get().value().eu())) {
            return ToriStatus.TIER_TOO_HIGH;
        }
        if (!link.linked()) {
            return ToriStatus.NO_METRONOME;
        }
        if (chronons < recipe.get().value().chronons()) {
            return ToriStatus.LOW_CHRONONS;
        }
        ServerLevel targetLevel = serverLevel.getServer().getLevel(target.dimension());
        if (targetLevel == null || !CompanionConfig.toriTargetEras().contains(EraChecks.eraOf(targetLevel))) {
            return ToriStatus.WRONG_ERA;
        }
        if (MeteorClaims.blockedBy(
                        targetLevel, target.pos(), recipe.get().value().radius() + 2, player.getUUID())
                .isPresent()) {
            return ToriStatus.CLAIMED;
        }
        return ToriStatus.PROCESSING;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ToriBlockEntity tori) {
        ServerLevel serverLevel = (ServerLevel) level;
        int room = CompanionConfig.toriChrononBuffer() - tori.chronons;
        int drawn = tori.link.draw(serverLevel, pos, room, CHRONON_RATE);
        if (drawn > 0) {
            tori.chronons += drawn;
            tori.setChanged();
        }
        switch (tori.status) {
            case PROCESSING -> tori.tickProcessing(serverLevel);
            case IN_FLIGHT -> tori.tickInFlight(serverLevel);
            default -> {}
        }
        if (tori.synced != tori.status) {
            tori.synced = tori.status;
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putString("Status", status.name());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void tickProcessing(ServerLevel serverLevel) {
        Optional<RecipeHolder<MeteorRecipe>> holder = selectedRecipe();
        if (holder.isEmpty() || activeTarget == null || operator == null) {
            status = ToriStatus.CANCELLED;
            setChanged();
            return;
        }
        MeteorRecipe recipe = holder.get().value();
        if (euStored < recipe.eu()) {
            return;
        }
        euStored -= recipe.eu();
        progress++;
        if (progress >= recipe.duration()) {
            strike = MeteorStrikes.get(serverLevel.getServer())
                    .launch(holder.get().id(), activeTarget, operator, recipe.radius());
            status = ToriStatus.IN_FLIGHT;
        }
        setChanged();
    }

    private void tickInFlight(ServerLevel serverLevel) {
        if (strike == null) {
            status = ToriStatus.CANCELLED;
            setChanged();
            return;
        }
        MeteorStrikes.State state = MeteorStrikes.get(serverLevel.getServer()).take(strike);
        if (state == MeteorStrikes.State.PENDING) {
            return;
        }
        status = state == null
                ? ToriStatus.CANCELLED
                : switch (state) {
                    case DONE -> ToriStatus.COMPLETE;
                    case BLOCKED -> ToriStatus.CLAIMED;
                    default -> ToriStatus.CANCELLED;
                };
        strike = null;
        setChanged();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        link.unlink();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Chip", chip.serializeNBT(registries));
        tag.putLong("Eu", euStored);
        tag.putInt("Chronons", chronons);
        tag.putString("Status", status.name());
        tag.putInt("Progress", progress);
        if (selected != null) {
            tag.putString("Selected", selected.toString());
        }
        if (activeTarget != null) {
            MeteorTarget.CODEC
                    .encodeStart(NbtOps.INSTANCE, activeTarget)
                    .result()
                    .ifPresent(nbt -> tag.put("Target", nbt));
        }
        if (operator != null) {
            tag.putUUID("Operator", operator);
        }
        if (strike != null) {
            tag.putUUID("Strike", strike);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        chip.deserializeNBT(registries, tag.getCompound("Chip"));
        euStored = tag.getLong("Eu");
        chronons = tag.getInt("Chronons");
        try {
            status = ToriStatus.valueOf(tag.getString("Status"));
        } catch (IllegalArgumentException e) {
            status = ToriStatus.IDLE;
        }
        progress = tag.getInt("Progress");
        selected = tag.contains("Selected") ? ResourceLocation.tryParse(tag.getString("Selected")) : null;
        activeTarget = tag.contains("Target")
                ? MeteorTarget.CODEC
                        .parse(NbtOps.INSTANCE, tag.get("Target"))
                        .result()
                        .orElse(null)
                : null;
        operator = tag.hasUUID("Operator") ? tag.getUUID("Operator") : null;
        strike = tag.hasUUID("Strike") ? tag.getUUID("Strike") : null;
    }
}
