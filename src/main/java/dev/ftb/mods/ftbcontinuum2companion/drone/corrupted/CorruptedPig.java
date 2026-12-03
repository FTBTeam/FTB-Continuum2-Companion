package dev.ftb.mods.ftbcontinuum2companion.drone.corrupted;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CorruptedPig extends Pig implements Corrupted {
    public CorruptedPig(EntityType<? extends Pig> type, Level level) {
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
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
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
    public Pig getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }
}
