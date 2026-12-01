package com.wraithhawit.rsapg.wireless;

import com.refinedmods.refinedstorage.api.network.energy.EnergyStorage;
import com.refinedmods.refinedstorage.api.network.impl.energy.EnergyStorageImpl;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.security.SecurityHelper;
import com.refinedmods.refinedstorage.common.api.support.energy.AbstractNetworkEnergyItem;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;
import com.refinedmods.refinedstorage.common.api.support.slotreference.SlotReference;
import com.refinedmods.refinedstorage.common.security.BuiltinPermission;

import java.util.Objects;
import javax.annotation.Nullable;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The Wireless Advanced Pattern Grid, built like Quartz Arsenal's {@code WirelessCraftingGridItem}:
 * shift-right-click a Controller to link it, then use it anywhere a Wireless Transmitter reaches.
 * The creative one needs no energy (no energy capability is registered for it, as in RS).
 */
public class WirelessAdvancedPatternGridItem extends AbstractNetworkEnergyItem {
    private final boolean creative;

    public WirelessAdvancedPatternGridItem(final boolean creative) {
        super(new Item.Properties().stacksTo(1), RefinedStorageApi.INSTANCE.getEnergyItemHelper(),
            RefinedStorageApi.INSTANCE.getNetworkItemHelper());
        this.creative = creative;
    }

    public EnergyStorage createEnergyStorage(final ItemStack stack) {
        final EnergyStorage energyStorage = new EnergyStorageImpl(Math.max(1, DefaultEnergyUsage.CAPACITY));
        return RefinedStorageApi.INSTANCE.asItemEnergyStorage(energyStorage, stack);
    }

    @Override
    protected void use(@Nullable final Component name, final ServerPlayer player, final SlotReference slotReference,
                       final NetworkItemContext context) {
        final Component correctedName = Objects.requireNonNullElse(name, Component.translatable(getDescriptionId()));
        final boolean isAllowed = context.resolveNetwork()
            .map(network -> SecurityHelper.isAllowed(player, BuiltinPermission.OPEN, network))
            .orElse(true);
        if (!isAllowed) {
            RefinedStorageApi.INSTANCE.sendNoPermissionToOpenMessage(player, correctedName);
            return;
        }
        final WirelessPatternGrid grid = new WirelessPatternGrid(player, context, slotReference, correctedName);
        Platform.INSTANCE.getMenuOpener().openMenu(player, grid);
    }

    public boolean isCreative() {
        return creative;
    }
}
