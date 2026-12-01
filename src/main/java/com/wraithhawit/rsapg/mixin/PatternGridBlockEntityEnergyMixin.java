package com.wraithhawit.rsapg.mixin;

import com.refinedmods.refinedstorage.common.autocrafting.patterngrid.PatternGridBlockEntity;
import com.wraithhawit.rsapg.wireless.DefaultEnergyUsage;
import com.wraithhawit.rsapg.wireless.WirelessPatternGrid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Charges a Wireless Advanced Pattern Grid's energy for clearing, encoding and recipe transfers,
 * the actions Quartz Arsenal's Wireless Crafting Grid charges for. These methods are package-private
 * in RS's pattern grid, so the wireless subclass can't override them; placed grids are untouched.
 */
@Mixin(value = PatternGridBlockEntity.class, remap = false)
public abstract class PatternGridBlockEntityEnergyMixin {
    @Unique
    private void rsapg$drain(final long amount) {
        if ((Object) this instanceof WirelessPatternGrid wireless) {
            wireless.drain(amount);
        }
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void rsapg$drainClear(final CallbackInfo ci) {
        rsapg$drain(DefaultEnergyUsage.CLEAR_MATRIX);
    }

    @Inject(method = "createPattern", at = @At("HEAD"))
    private void rsapg$drainEncode(final CallbackInfo ci) {
        rsapg$drain(DefaultEnergyUsage.ENCODE);
    }

    @Inject(method = {"transferCraftingRecipe", "transferProcessingRecipe", "transferStonecutterRecipe",
        "transferSmithingTableRecipe"}, at = @At("HEAD"))
    private void rsapg$drainTransfer(final CallbackInfo ci) {
        rsapg$drain(DefaultEnergyUsage.RECIPE_TRANSFER);
    }
}
