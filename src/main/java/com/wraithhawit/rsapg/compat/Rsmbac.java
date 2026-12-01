package com.wraithhawit.rsapg.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/** rsmbac (multiblock autocrafter), if installed. rsmbac classes are touched only from {@link RsmbacImpl}. */
public final class Rsmbac {
    private static final boolean LOADED = ModList.get().isLoaded("rsmbac");

    private Rsmbac() {
    }

    public static boolean isController(final BlockEntity be) {
        return LOADED && RsmbacImpl.isController(be);
    }

    /** Empty Pattern Storage slots of the structure the controller at {@code pos} belongs to. */
    public static int freeSlots(final Level level, final BlockPos pos) {
        return LOADED ? RsmbacImpl.freeSlots(level, pos) : 0;
    }

    /** Removes every pattern matching the test from the structure; returns how many (tests only). */
    public static int removeIf(final Level level, final BlockPos pos, final java.util.function.Predicate<ItemStack> test) {
        return LOADED ? RsmbacImpl.removeIf(level, pos, test) : 0;
    }

    private static volatile boolean hasCardLooked;
    @javax.annotation.Nullable
    private static volatile java.lang.reflect.Method hasCardMethod;

    /**
     * True when the autocrafter holds a Wireless Autocrafting Card (rsmbac 0.12.6+ answers; older
     * rsmbac, or none, means false). A carded autocrafter sends items only.
     */
    public static boolean hasCard(final BlockEntity be) {
        if (!LOADED) {
            return false;
        }
        if (!hasCardLooked) {
            try {
                hasCardMethod = Class.forName("com.wraithhawit.rsmbac.wireless.WirelessCardApi")
                    .getMethod("hasCard", BlockEntity.class);
            } catch (final ReflectiveOperationException | LinkageError e) {
                hasCardMethod = null;
            }
            hasCardLooked = true;
        }
        final java.lang.reflect.Method method = hasCardMethod;
        if (method == null) {
            return false;
        }
        try {
            return (Boolean) method.invoke(null, be);
        } catch (final ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    /** Puts a pattern into the structure's first free Pattern Storage slot; false if none takes it. */
    public static boolean place(final Level level, final BlockPos pos, final ItemStack pattern) {
        return LOADED && RsmbacImpl.place(level, pos, pattern);
    }
}
