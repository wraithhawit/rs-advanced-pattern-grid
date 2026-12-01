package com.wraithhawit.rsapg.wireless;

import com.refinedmods.refinedstorage.api.network.node.grid.GridExtractMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridInsertMode;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManager;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.ExtractableStorage;
import com.refinedmods.refinedstorage.api.storage.InsertableStorage;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;

/**
 * Grid operations that charge the item's energy, a copy of RS's (package-private)
 * {@code WirelessGridOperations} that Quartz Arsenal also copies.
 */
final class WirelessPatternGridOperations implements GridOperations {
    private final GridOperations delegate;
    private final NetworkItemContext context;
    private final GridWatcherManager watchers;

    WirelessPatternGridOperations(final GridOperations delegate, final NetworkItemContext context,
                                  final GridWatcherManager watchers) {
        this.delegate = delegate;
        this.context = context;
        this.watchers = watchers;
    }

    @Override
    public boolean extract(final ResourceKey resource, final GridExtractMode extractMode,
                           final InsertableStorage destination) {
        final boolean success = delegate.extract(resource, extractMode, destination);
        if (success) {
            drain(DefaultEnergyUsage.EXTRACT);
        }
        return success;
    }

    @Override
    public boolean insert(final ResourceKey resource, final GridInsertMode insertMode,
                          final ExtractableStorage source) {
        final boolean success = delegate.insert(resource, insertMode, source);
        if (success) {
            drain(DefaultEnergyUsage.INSERT);
        }
        return success;
    }

    private void drain(final long amount) {
        final boolean wasActive = context.isActive();
        context.drainEnergy(amount);
        final boolean isActive = context.isActive();
        if (wasActive != isActive) {
            watchers.activeChanged(isActive);
        }
    }
}
