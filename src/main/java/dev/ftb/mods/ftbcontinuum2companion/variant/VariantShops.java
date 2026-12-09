package dev.ftb.mods.ftbcontinuum2companion.variant;

import dev.ftb.mods.ftbeconomy.api.FTBEconomyAPI;
import dev.ftb.mods.ftbeconomy.api.resource.TradeResourceBundle;
import dev.ftb.mods.ftbeconomy.api.shop.ServerShop;
import dev.ftb.mods.ftbeconomy.api.shop.ShopManager;
import dev.ftb.mods.ftbeconomy.api.shop.TradeOffer;
import dev.ftb.mods.ftbeconomy.registry.menu.ShopMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VariantShops {
    private static final Logger LOGGER = LoggerFactory.getLogger(VariantShops.class);

    private VariantShops() {}

    public static void syncAll() {
        ShopManager shops = FTBEconomyAPI.api().getShopManager();
        for (Map.Entry<ResourceLocation, VariantDefinition> entry :
                VariantDefinitions.all().entrySet()) {
            try {
                sync(shops, entry.getKey(), entry.getValue());
            } catch (RuntimeException e) {
                LOGGER.error("[variants] could not set up the shop for {}", entry.getKey(), e);
            }
        }
    }

    private static void sync(ShopManager shops, ResourceLocation id, VariantDefinition definition) {
        Component name = Component.translatable(definition.name());
        ServerShop shop = shops.getServerShopByName(definition.shop())
                .orElseGet(() -> shops.createServerShop(definition.shop(), name));
        shop.setDisplayName(name);

        List<Pair> wanted = new ArrayList<>();
        for (VariantDefinition.Offer offer : definition.offers()) {
            wanted.add(new Pair(
                    FTBEconomyAPI.api().makeBundle(offer.offering()),
                    FTBEconomyAPI.api().makeBundle(offer.asking()),
                    offer.stage().orElse("")));
        }
        if (matches(shop, wanted)) {
            return;
        }
        for (TradeOffer existing : List.copyOf(shop.allOffers())) {
            shop.withdrawOffer(existing, false);
        }
        int added = 0;
        for (Pair pair : wanted) {
            TradeOffer offer = TradeOffer.builder(shop, pair.offering(), pair.asking())
                    .infinite(true)
                    .gameStage(pair.stage())
                    .build();
            if (shop.addOffer(offer).isPresent()) {
                added++;
            } else {
                LOGGER.warn("[variants] FTB Economy refused an offer for {} in shop {}", id, definition.shop());
            }
        }
        LOGGER.info("[variants] rebuilt shop {} for {} with {} offer(s)", definition.shop(), id, added);
    }

    private static boolean matches(ServerShop shop, List<Pair> wanted) {
        List<Pair> remaining = new ArrayList<>(wanted);
        for (TradeOffer existing : shop.allOffers()) {
            if (!existing.isInfiniteOffer()
                    || !remaining.remove(new Pair(existing.offering(), existing.asking(), stageOf(existing)))) {
                return false;
            }
        }
        return remaining.isEmpty();
    }

    public static boolean open(ServerPlayer player, String shop) {
        CommandSourceStack source =
                player.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        try {
            return player.server
                            .getCommands()
                            .getDispatcher()
                            .execute("ftbeconomyadmin server-shop open " + shop, source)
                    > 0;
        } catch (Exception e) {
            LOGGER.warn("[variants] could not open shop {} for {}: {}", shop, player.getScoreboardName(), e.toString());
            return false;
        }
    }

    public static void closeIfOpen(ServerPlayer player) {
        if (player.containerMenu instanceof ShopMenu) {
            player.closeContainer();
        }
    }

    private static String stageOf(TradeOffer offer) {
        return offer.getGameStage() == null ? "" : offer.getGameStage();
    }

    private record Pair(TradeResourceBundle offering, TradeResourceBundle asking, String stage) {}
}
