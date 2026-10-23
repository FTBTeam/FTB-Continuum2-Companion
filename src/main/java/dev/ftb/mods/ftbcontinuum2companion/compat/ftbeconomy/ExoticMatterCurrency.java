package dev.ftb.mods.ftbcontinuum2companion.compat.ftbeconomy;

import dev.ftb.mods.ftbeconomy.api.FTBEconomyAPI;
import dev.ftb.mods.ftbeconomy.api.account.PlayerAccount;
import dev.ftb.mods.ftblibrary.integration.currency.CurrencyHelper;
import dev.ftb.mods.ftblibrary.integration.currency.CurrencyProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

public final class ExoticMatterCurrency implements CurrencyProvider {
    private static final ExoticMatterCurrency INSTANCE = new ExoticMatterCurrency();

    private ExoticMatterCurrency() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(FMLLoadCompleteEvent.class, event -> activate());
        NeoForge.EVENT_BUS.addListener(ServerStartingEvent.class, event -> activate());
    }

    private static void activate() {
        CurrencyHelper.getInstance().setActiveImpl(INSTANCE);
    }

    @Override
    public String getName() {
        return "exotic_matter";
    }

    @Override
    public int getTotalCurrency(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, account(serverPlayer).getBalance());
    }

    @Override
    public boolean takeCurrency(Player player, int amount) {
        return amount >= 0
                && player instanceof ServerPlayer serverPlayer
                && account(serverPlayer).withdrawFunds(amount);
    }

    @Override
    public void giveCurrency(Player player, int amount) {
        if (amount > 0 && player instanceof ServerPlayer serverPlayer) {
            account(serverPlayer).depositFunds(amount);
        }
    }

    @Override
    public Component coinName(boolean plural) {
        return Component.translatable("trade_resource_type.ftbeconomy.ftbcoin");
    }

    private static PlayerAccount account(ServerPlayer player) {
        return FTBEconomyAPI.api().getAccountManager().getOrCreatePlayerAccount(player);
    }
}
