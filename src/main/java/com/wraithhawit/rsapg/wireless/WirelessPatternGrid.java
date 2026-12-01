package com.wraithhawit.rsapg.wireless;

import com.refinedmods.refinedstorage.api.autocrafting.calculation.CancellationToken;
import com.refinedmods.refinedstorage.api.autocrafting.preview.Preview;
import com.refinedmods.refinedstorage.api.autocrafting.preview.TreePreview;
import com.refinedmods.refinedstorage.api.autocrafting.task.TaskId;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.autocrafting.AutocraftingNetworkComponent;
import com.refinedmods.refinedstorage.api.network.energy.EnergyNetworkComponent;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManager;
import com.refinedmods.refinedstorage.api.network.impl.node.grid.GridWatcherManagerImpl;
import com.refinedmods.refinedstorage.api.network.node.grid.EmptyGridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridOperations;
import com.refinedmods.refinedstorage.api.network.node.grid.GridWatcher;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.resource.ResourceKey;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.api.storage.NoopStorage;
import com.refinedmods.refinedstorage.api.storage.Storage;
import com.refinedmods.refinedstorage.api.storage.TrackedResourceAmount;
import com.refinedmods.refinedstorage.api.storage.root.RootStorage;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.security.PlatformSecurityNetworkComponent;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.storage.root.FuzzyRootStorage;
import com.refinedmods.refinedstorage.common.api.support.network.item.NetworkItemContext;
import com.refinedmods.refinedstorage.common.api.support.resource.PlatformResourceKey;
import com.refinedmods.refinedstorage.common.api.support.resource.ResourceType;
import com.refinedmods.refinedstorage.common.api.support.slotreference.SlotReference;
import com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternGridBlockEntity;
import com.refinedmods.refinedstorage.common.grid.AbstractGridContainerMenu;
import com.refinedmods.refinedstorage.common.grid.FuzzyGridOperations;
import com.refinedmods.refinedstorage.common.grid.SecuredGridOperations;
import com.wraithhawit.rsapg.ModBlocks;
import com.wraithhawit.rsapg.mixin.AbstractBaseContainerMenuAccessor;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/**
 * The Wireless Advanced Pattern Grid's backend: an Advanced Pattern Grid that is never placed in the
 * world and reaches its network through the item, like Quartz Arsenal's {@code WirelessCraftingGrid}
 * and RS's {@code WirelessAutocraftingMonitor}.
 *
 * <p>Those two implement the interface their block also implements ({@code CraftingGrid},
 * {@code AutocraftingMonitor}) and RS's menu runs on top of it. RS has no such interface for the
 * pattern grid: {@code PatternGridContainerMenu} takes a {@code PatternGridBlockEntity}, and every
 * rsapg feature (encode with blanks from the network, upgrades, recipe-tree dump, auto-place, spare
 * blanks) is written against it too. So this <i>is</i> one, and overrides what QA's class does:
 * every network access goes through the {@link NetworkItemContext} (transmitter range, energy), and
 * the grid's contents live on the item ({@link WirelessPatternGridState}) instead of in a chunk.
 *
 * <p>It is safe to have an unplaced one: RS adds a block entity's node to the network graph only in
 * {@code clearRemoved()}, which runs when it is placed, and this one never is. {@link #setChanged()}
 * writes to the item instead of marking a chunk dirty, so nothing happens at its nominal position.
 */
public final class WirelessPatternGrid extends PatternGridBlockEntity {
    private final GridWatcherManager watchers = new GridWatcherManagerImpl();
    @Nullable
    private ServerPlayer player;
    @Nullable
    private NetworkItemContext context;
    @Nullable
    private SlotReference slotReference;
    private Component name = Component.empty();
    /** True until the item's state is loaded: changes made while loading are not written back. */
    private boolean loading = true;

    public WirelessPatternGrid(final ServerPlayer player, final NetworkItemContext context,
                               final SlotReference slotReference, final Component name) {
        super(BlockPos.ZERO, ModBlocks.ADVANCED_PATTERN_GRID.getDefault().defaultBlockState());
        this.player = player;
        this.context = context;
        this.slotReference = slotReference;
        this.name = name;
        slotReference.resolve(player)
            .map(stack -> stack.get(ModWireless.STATE.get()))
            .ifPresent(state -> loadCustomOnly(state.tag(), player.registryAccess()));
        // After loading, so RS works out the crafting/smithing results and stonecutter recipes.
        setLevel(player.level());
        loading = false;
    }

    /** Charges the item; called for opening, encoding, clearing, transfers and autocrafting. */
    public void drain(final long amount) {
        if (context != null) {
            context.drainEnergy(amount);
        }
    }

    /** Writes the grid to the item, like QA writing its 3x3 on every change. */
    @Override
    public void setChanged() {
        if (loading || player == null || slotReference == null) {
            return;
        }
        final var tag = saveCustomOnly(player.registryAccess());
        slotReference.resolve(player).ifPresent(stack ->
            stack.set(ModWireless.STATE.get(), new WirelessPatternGridState(tag)));
    }

    @Override
    public Component getName() {
        return name;
    }

    @Override
    @Nullable
    public AbstractGridContainerMenu createMenu(final int syncId, final Inventory inventory, final Player menuPlayer) {
        final AbstractGridContainerMenu menu = super.createMenu(syncId, inventory, menuPlayer);
        if (menu != null && slotReference != null) {
            // As QA does: the grid's own item can't be moved while it is open.
            ((AbstractBaseContainerMenuAccessor) menu).rsapg$setDisabledSlot(slotReference);
        }
        return menu;
    }

    // ------------------------------------------------------------ network, through the item

    private Optional<Network> network() {
        return context == null ? Optional.empty() : context.resolveNetwork();
    }

    private Optional<StorageNetworkComponent> getStorage() {
        return network().map(network -> network.getComponent(StorageNetworkComponent.class));
    }

    private Optional<PlatformSecurityNetworkComponent> getSecurity() {
        return network().map(network -> network.getComponent(PlatformSecurityNetworkComponent.class));
    }

    private Optional<AutocraftingNetworkComponent> getAutocrafting() {
        return network().map(network -> network.getComponent(AutocraftingNetworkComponent.class));
    }

    @Override
    @Nullable
    public Network getNetworkForItem() {
        return network().orElse(null);
    }

    @Override
    public boolean isGridActive() {
        if (context == null) {
            return false;
        }
        final boolean networkActive = network()
            .map(network -> !RefinedStorageApi.INSTANCE.isEnergyRequired()
                || network.getComponent(EnergyNetworkComponent.class).getStored() > 0)
            .orElse(false);
        return networkActive && context.isActive();
    }

    @Override
    public List<TrackedResourceAmount> getResources(final Class<? extends Actor> actorType) {
        return getStorage().map(storage -> storage.getResources(actorType)).orElse(Collections.emptyList());
    }

    @Override
    public Set<PlatformResourceKey> getAutocraftableResources() {
        return getAutocrafting()
            .map(AutocraftingNetworkComponent::getOutputs)
            .map(outputs -> outputs.stream()
                .filter(PlatformResourceKey.class::isInstance)
                .map(PlatformResourceKey.class::cast)
                .collect(Collectors.toSet()))
            .orElse(Collections.emptySet());
    }

    @Override
    public GridOperations createOperations(final ResourceType resourceType, final ServerPlayer operator) {
        if (context == null) {
            return EmptyGridOperations.INSTANCE;
        }
        return getStorage()
            .flatMap(rootStorage -> getSecurity()
                .map(security -> createGridOperations(resourceType, operator, rootStorage, security)))
            .map(operations -> (GridOperations) new WirelessPatternGridOperations(operations, context, watchers))
            .orElse(EmptyGridOperations.INSTANCE);
    }

    private static GridOperations createGridOperations(final ResourceType resourceType, final ServerPlayer operator,
                                                       final RootStorage rootStorage,
                                                       final PlatformSecurityNetworkComponent security) {
        final GridOperations operations = resourceType.createGridOperations(rootStorage, new PlayerActor(operator));
        final SecuredGridOperations secured = new SecuredGridOperations(operator, security, operations);
        if (rootStorage instanceof FuzzyRootStorage fuzzyRootStorage) {
            return new FuzzyGridOperations(operator, fuzzyRootStorage, secured);
        }
        return secured;
    }

    @Override
    public Storage getItemStorage() {
        return getStorage().map(Storage.class::cast).orElseGet(NoopStorage::new);
    }

    @Override
    public void addWatcher(final GridWatcher watcher, final Class<? extends Actor> actorType) {
        drain(DefaultEnergyUsage.OPEN);
        watchers.addWatcher(watcher, actorType, getStorage().orElse(null));
    }

    @Override
    public void removeWatcher(final GridWatcher watcher) {
        final StorageNetworkComponent storage = context == null ? null : context.resolveNetwork(true)
            .map(network -> network.getComponent(StorageNetworkComponent.class))
            .orElse(null);
        watchers.removeWatcher(watcher, storage);
    }

    @Override
    public CompletableFuture<Optional<Preview>> getPreview(final ResourceKey resource, final long amount,
                                                           final CancellationToken cancellationToken) {
        return getAutocrafting()
            .map(autocrafting -> autocrafting.getPreview(resource, amount, cancellationToken))
            .orElseGet(() -> CompletableFuture.completedFuture(Optional.empty()));
    }

    @Override
    public CompletableFuture<Optional<TreePreview>> getTreePreview(final ResourceKey resource, final long amount,
                                                                   final CancellationToken cancellationToken) {
        return getAutocrafting()
            .map(autocrafting -> autocrafting.getTreePreview(resource, amount, cancellationToken))
            .orElseGet(() -> CompletableFuture.completedFuture(Optional.empty()));
    }

    @Override
    public CompletableFuture<Long> getMaxAmount(final ResourceKey resource, final CancellationToken cancellationToken) {
        return getAutocrafting()
            .map(autocrafting -> autocrafting.getMaxAmount(resource, cancellationToken))
            .orElseGet(() -> CompletableFuture.completedFuture(0L));
    }

    @Override
    public Optional<TaskId> startTask(final ResourceKey resource, final long amount, final Actor actor,
                                      final boolean notify, final CancellationToken cancellationToken) {
        return getAutocrafting()
            .flatMap(autocrafting -> autocrafting.startTask(resource, amount, actor, notify, cancellationToken))
            .map(taskId -> {
                drain(DefaultEnergyUsage.AUTOCRAFTING);
                return taskId;
            });
    }

    /** The menu stays open wherever the player goes; the context goes inactive out of range instead. */
    @Override
    public boolean canMenuStayOpen(final Player menuPlayer) {
        return true;
    }
}
