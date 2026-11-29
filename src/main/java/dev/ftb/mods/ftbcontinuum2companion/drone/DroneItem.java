package dev.ftb.mods.ftbcontinuum2companion.drone;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

public class DroneItem extends Item {
    private final Supplier<? extends EntityType<? extends AbstractDrone>> type;

    public DroneItem(Supplier<? extends EntityType<? extends AbstractDrone>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        AbstractDrone drone = type.get().create(level);
        if (drone == null) {
            return InteractionResult.FAIL;
        }
        drone.moveTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, context.getRotation(), 0.0F);
        drone.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.SPAWN_EGG, null);
        drone.placeCrafted(context.getPlayer(), DroneModules.read(context.getItemInHand()));
        level.addFreshEntity(drone);
        context.getItemInHand().consume(1, context.getPlayer());
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        DroneModuleItem.describe(stack, tooltip);
    }
}
