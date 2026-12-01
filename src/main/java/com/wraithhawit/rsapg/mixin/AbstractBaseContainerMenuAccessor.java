package com.wraithhawit.rsapg.mixin;

import com.refinedmods.refinedstorage.common.api.support.slotreference.SlotReference;
import com.refinedmods.refinedstorage.common.support.AbstractBaseContainerMenu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets the Wireless Advanced Pattern Grid lock its own item in the menu, as Quartz Arsenal does. */
@Mixin(value = AbstractBaseContainerMenu.class, remap = false)
public interface AbstractBaseContainerMenuAccessor {
    @Accessor("disabledSlot")
    void rsapg$setDisabledSlot(SlotReference slotReference);
}
