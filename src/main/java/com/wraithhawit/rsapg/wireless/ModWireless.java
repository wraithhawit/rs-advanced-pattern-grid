package com.wraithhawit.rsapg.wireless;

import com.refinedmods.refinedstorage.neoforge.support.energy.EnergyStorageAdapter;
import com.wraithhawit.rsapg.ModBlocks;
import com.wraithhawit.rsapg.RSAPG;

import java.util.function.Supplier;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the Wireless Advanced Pattern Grid items, their state component and energy capability. */
public final class ModWireless {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RSAPG.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WirelessPatternGridState>> STATE =
        COMPONENTS.register("wireless_pattern_grid", () -> DataComponentType.<WirelessPatternGridState>builder()
            .persistent(WirelessPatternGridState.CODEC)
            .networkSynchronized(WirelessPatternGridState.STREAM_CODEC)
            .build());

    public static final DeferredHolder<Item, WirelessAdvancedPatternGridItem> WIRELESS_ADVANCED_PATTERN_GRID =
        ModBlocks.ITEMS.register("wireless_advanced_pattern_grid", () -> new WirelessAdvancedPatternGridItem(false));
    public static final DeferredHolder<Item, WirelessAdvancedPatternGridItem> CREATIVE_WIRELESS_ADVANCED_PATTERN_GRID =
        ModBlocks.ITEMS.register("creative_wireless_advanced_pattern_grid", () -> new WirelessAdvancedPatternGridItem(true));

    private ModWireless() {
    }

    /** Before {@code ModBlocks.register}, which registers the shared item register on the bus. */
    public static void register(final IEventBus modBus) {
        COMPONENTS.register(modBus);
        modBus.addListener(ModWireless::onRegisterCapabilities);
    }

    /** Like RS and QA: only the non-creative item has an energy store. */
    private static void onRegisterCapabilities(final RegisterCapabilitiesEvent event) {
        final Supplier<WirelessAdvancedPatternGridItem> item = WIRELESS_ADVANCED_PATTERN_GRID;
        event.registerItem(Capabilities.EnergyStorage.ITEM,
            (stack, ctx) -> new EnergyStorageAdapter(item.get().createEnergyStorage(stack)), item.get());
    }
}
