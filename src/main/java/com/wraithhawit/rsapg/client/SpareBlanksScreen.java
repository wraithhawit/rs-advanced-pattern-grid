package com.wraithhawit.rsapg.client;

import com.refinedmods.refinedstorage.common.content.Items;
import com.refinedmods.refinedstorage.common.support.amount.AbstractAmountScreen;
import com.refinedmods.refinedstorage.common.support.amount.AmountScreenConfiguration;
import com.refinedmods.refinedstorage.common.support.amount.IntegerAmountOperations;
import com.refinedmods.refinedstorage.common.support.containermenu.ClientProperty;
import com.wraithhawit.rsapg.AdvancedGridState;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/**
 * Sets how many spare blank patterns an advanced grid's Autocrafting Upgrade keeps in the network,
 * 1-64. Opened by clicking the faded blank-pattern icon on the grid.
 *
 * <p>Laid out exactly like Refined Storage's own "Configure amount" screen
 * ({@code ResourceAmountScreen}): same texture, +1/+10/+64 above, -1/-10/-64 below, the amount field
 * on the left and the item in the box on the right (a blank pattern here). Confirming sends the
 * value through the grid menu's {@code SPARE_BLANKS} property, and closing returns to the grid.
 */
public final class SpareBlanksScreen
    extends AbstractAmountScreen<SpareBlanksScreen.DummyMenu, Integer> {
    private static final ResourceLocation TEXTURE =
        ResourceLocation.fromNamespaceAndPath("refinedstorage", "textures/gui/resource_amount.png");
    /** Where RS's amount screen puts the resource in its box. */
    private static final int ITEM_X = 89;
    private static final int ITEM_Y = 48;

    private final ClientProperty<Integer> property;
    private final ItemStack icon = new ItemStack(Items.INSTANCE.getPattern());

    public SpareBlanksScreen(final Screen parent, final Inventory playerInventory,
                             final ClientProperty<Integer> property) {
        super(
            new DummyMenu(),
            parent,
            playerInventory,
            Component.translatable("gui.refinedstorage.configure_amount"),
            AmountScreenConfiguration.AmountScreenConfigurationBuilder.<Integer>create()
                .withInitialAmount(AdvancedGridState.clampSpareBlanks(property.getValue()))
                .withIncrementsTop(1, 10, 64)
                .withIncrementsBottom(-1, -10, -64)
                .withIncrementsBottomStartPosition(new Vector3f(7, 72, 0))
                .withAmountFieldPosition(new Vector3f(9, 51, 0))
                .withActionButtonsStartPosition(new Vector3f(114, 22, 0))
                .withMinAmount(() -> AdvancedGridState.MIN_SPARE_BLANKS)
                .withMaxAmount(AdvancedGridState.MAX_SPARE_BLANKS)
                .withResetAmount(AdvancedGridState.MIN_SPARE_BLANKS)
                .build(),
            IntegerAmountOperations.INSTANCE
        );
        this.property = property;
        this.imageWidth = 180;
        this.imageHeight = 99;
    }

    @Override
    protected boolean confirm(final Integer amount) {
        property.setValue(AdvancedGridState.clampSpareBlanks(amount));
        return true;
    }

    @Override
    protected ResourceLocation getTexture() {
        return TEXTURE;
    }

    @Override
    public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTicks) {
        super.render(graphics, mouseX, mouseY, partialTicks);
        graphics.renderItem(icon, leftPos + ITEM_X, topPos + ITEM_Y);
    }

    /** The amount screen has no slots of its own; RS's dummy menu has a constructor we can't reach. */
    public static final class DummyMenu extends AbstractContainerMenu {
        DummyMenu() {
            super(null, 0);
        }

        @Override
        public ItemStack quickMoveStack(final Player player, final int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(final Player player) {
            return true;
        }
    }
}
