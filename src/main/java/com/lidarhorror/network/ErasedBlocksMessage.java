/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.network.FriendlyByteBuf
 */
package com.lidarhorror.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record ErasedBlocksMessage(int source, List<BlockPos> blocks, int duration) {
    public ErasedBlocksMessage {
        if (source < 1 || blocks.size() > 64 || duration < 1 || duration > 2400) {
            throw new IllegalArgumentException("Invalid removed block region");
        }
        blocks = List.copyOf(blocks);
    }

    public void encode(FriendlyByteBuf b) {
        b.writeVarInt(this.source);
        b.writeVarInt(this.duration);
        b.writeVarInt(this.blocks.size());
        this.blocks.forEach(arg_0 -> ((FriendlyByteBuf)b).lambda$readWithCodec$0(arg_0));
    }

    public static ErasedBlocksMessage decode(FriendlyByteBuf b) {
        int source = b.readVarInt();
        int duration = b.readVarInt();
        int count = b.readVarInt();
        if (count < 0 || count > 64) {
            throw new IllegalArgumentException("Too many blocks");
        }
        ArrayList<BlockPos> blocks = new ArrayList<BlockPos>();
        for (int i = 0; i < count; ++i) {
            blocks.add(b.readFixedBitSet());
        }
        return new ErasedBlocksMessage(source, blocks, duration);
    }
}

