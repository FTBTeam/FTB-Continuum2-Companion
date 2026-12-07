package dev.ftb.mods.ftbcontinuum2companion.drone.corrupted;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class CorruptedSheep extends Sheep implements Corrupted {
    public CorruptedSheep(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    protected void registerGoals() {
        CorruptedAi.goals(this);
    }

    @Override
    protected void customServerAiStep() {
        if (getAge() != 0) {
            resetLove();
        }
    }

    @Override
    public void shear(SoundSource source) {
        level().playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1.0F, 1.0F);
        setSheared(true);
        spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH), 1);
    }

    @Override
    public List<ItemStack> onSheared(Player player, ItemStack item, Level level, BlockPos pos) {
        level.playSound(
                null,
                this,
                SoundEvents.SHEEP_SHEAR,
                player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS,
                1.0F,
                1.0F);
        setSheared(true);
        return List.of(new ItemStack(Items.ROTTEN_FLESH));
    }

    @Override
    public void setTarget(LivingEntity target) {
        if (target instanceof Player p && !CorruptedAi.mayTarget(this, p)) {
            target = null;
        }
        super.setTarget(target);
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public void setInLove(Player player) {}

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Override
    public Sheep getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }
}
