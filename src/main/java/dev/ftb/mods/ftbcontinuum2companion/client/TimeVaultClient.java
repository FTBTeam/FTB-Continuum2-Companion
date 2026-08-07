package dev.ftb.mods.ftbcontinuum2companion.client;

import dev.ftb.mods.ftbcontinuum2companion.client.gui.TimeVaultScreen;
import dev.ftb.mods.ftbcontinuum2companion.timevault.TimeVault;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

public final class TimeVaultClient {
    private TimeVaultClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(TimeVaultClient::registerScreens);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(TimeVault.TIME_VAULT_MENU.get(), TimeVaultScreen::new);
    }
}
