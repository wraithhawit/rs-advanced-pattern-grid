package com.wraithhawit.rsapg.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.support.network.item.NetworkItemPropertyFunction;
import com.wraithhawit.rsapg.wireless.ModWireless;

import javax.annotation.Nullable;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side of the Wireless Advanced Pattern Grid, as Quartz Arsenal's client initializer does it:
 * an unbound "open" key that uses the item from the inventory or a Curios slot, and RS's
 * linked/unlinked item property for the active and inactive textures.
 */
public final class WirelessClient {
    @Nullable
    private static KeyMapping openKey;

    private WirelessClient() {
    }

    public static void register(final IEventBus modBus) {
        modBus.addListener(WirelessClient::onRegisterKeyMappings);
        modBus.addListener(WirelessClient::onClientSetup);
    }

    private static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
        openKey = new KeyMapping("key.rsapg.open_wireless_advanced_pattern_grid", KeyConflictContext.IN_GAME,
            InputConstants.UNKNOWN, "key.categories.rsapg");
        event.register(openKey);
    }

    private static void onClientSetup(final FMLClientSetupEvent event) {
        NeoForge.EVENT_BUS.addListener((InputEvent.Key e) -> handleInput());
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseButton.Pre e) -> handleInput());
        event.enqueueWork(() -> {
            ItemProperties.register(ModWireless.WIRELESS_ADVANCED_PATTERN_GRID.get(),
                NetworkItemPropertyFunction.NAME, new NetworkItemPropertyFunction());
            ItemProperties.register(ModWireless.CREATIVE_WIRELESS_ADVANCED_PATTERN_GRID.get(),
                NetworkItemPropertyFunction.NAME, new NetworkItemPropertyFunction());
        });
    }

    private static void handleInput() {
        final LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || openKey == null) {
            return;
        }
        while (openKey.consumeClick()) {
            RefinedStorageApi.INSTANCE.useSlotReferencedItem(player,
                ModWireless.WIRELESS_ADVANCED_PATTERN_GRID.get(), ModWireless.CREATIVE_WIRELESS_ADVANCED_PATTERN_GRID.get());
        }
    }
}
