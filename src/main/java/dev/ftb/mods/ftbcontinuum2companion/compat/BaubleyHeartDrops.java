package dev.ftb.mods.ftbcontinuum2companion.compat;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

public final class BaubleyHeartDrops {
    private static final Set<ResourceLocation> HEARTS = Set.of(
            ResourceLocation.fromNamespaceAndPath("bhc", "red_heart"),
            ResourceLocation.fromNamespaceAndPath("bhc", "yellow_heart"),
            ResourceLocation.fromNamespaceAndPath("bhc", "green_heart"),
            ResourceLocation.fromNamespaceAndPath("bhc", "blue_heart"));

    private BaubleyHeartDrops() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDropsEvent.class, BaubleyHeartDrops::onDrops);
    }

    private static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Mob || event.getEntity() instanceof Player) {
            return;
        }
        event.getDrops().removeIf(BaubleyHeartDrops::isHeart);
    }

    private static boolean isHeart(ItemEntity drop) {
        return HEARTS.contains(BuiltInRegistries.ITEM.getKey(drop.getItem().getItem()));
    }
}
