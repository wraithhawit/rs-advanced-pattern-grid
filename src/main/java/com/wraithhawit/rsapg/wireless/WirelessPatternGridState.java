package com.wraithhawit.rsapg.wireless;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a Wireless Advanced Pattern Grid holds, stored on the item: the same tag a placed pattern
 * grid saves (recipe matrix, processing / stonecutter / smithing contents, pattern slots, pattern
 * type, fuzzy mode) plus rsapg's upgrades, auto-place and spare-blank count. Quartz Arsenal keeps
 * its 3x3 on the item the same way ({@code WirelessCraftingGridState}); this covers the whole grid.
 */
public record WirelessPatternGridState(CompoundTag tag) {
    public static final Codec<WirelessPatternGridState> CODEC =
        CompoundTag.CODEC.xmap(WirelessPatternGridState::new, WirelessPatternGridState::tag);
    public static final StreamCodec<ByteBuf, WirelessPatternGridState> STREAM_CODEC =
        ByteBufCodecs.COMPOUND_TAG.map(WirelessPatternGridState::new, WirelessPatternGridState::tag);
}
