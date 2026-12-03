package dev.ftb.mods.ftbcontinuum2companion.drone.corrupted;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class CorruptedChicken extends Chicken implements Corrupted {
    private int layTime;

    public CorruptedChicken(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        layTime = random.nextInt(6000) + 6000;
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
    public void aiStep() {
        eggTime = Integer.MAX_VALUE;
        super.aiStep();
        if (!level().isClientSide() && isAlive() && !isBaby() && !isChickenJockey() && --layTime <= 0) {
            spawnAtLocation(new ItemStack(Items.ROTTEN_FLESH));
            layTime = random.nextInt(6000) + 6000;
        }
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
    public Chicken getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }
}
