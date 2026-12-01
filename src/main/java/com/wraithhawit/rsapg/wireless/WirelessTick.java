package com.wraithhawit.rsapg.wireless;

import com.wraithhawit.rsapg.AdvancedGridLogic;
import com.wraithhawit.rsapg.menu.AdvancedMenu;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A placed Advanced Pattern Grid gets rsapg's tick (spare blanks, an encode waiting for a crafted
 * blank) from its block ticker. The wireless one is ticked while its menu is open.
 */
public final class WirelessTick {
    private WirelessTick() {
    }

    public static void onPlayerTick(final PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
            && player.containerMenu instanceof AdvancedMenu menu
            && menu.rsapg$grid() instanceof WirelessPatternGrid grid) {
            AdvancedGridLogic.tick(grid);
        }
    }
}
