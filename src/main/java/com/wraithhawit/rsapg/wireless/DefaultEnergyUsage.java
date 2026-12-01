package com.wraithhawit.rsapg.wireless;

/**
 * Energy use of the Wireless Advanced Pattern Grid, in RS energy units. The values are Quartz
 * Arsenal's Wireless Crafting Grid defaults ({@code DefaultEnergyUsage} there), plus the same cost
 * for encoding a pattern. rsapg has no config file, so these are constants.
 */
public final class DefaultEnergyUsage {
    public static final long CAPACITY = 1000;
    public static final long OPEN = 5;
    public static final long ENCODE = 5;
    public static final long AUTOCRAFTING = 10;
    public static final long CLEAR_MATRIX = 5;
    public static final long RECIPE_TRANSFER = 5;
    /** RS's Wireless Grid charges for moving items in and out; same here. */
    public static final long EXTRACT = 1;
    public static final long INSERT = 1;

    private DefaultEnergyUsage() {
    }
}
