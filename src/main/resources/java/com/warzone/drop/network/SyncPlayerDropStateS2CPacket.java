package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPlayerDropStateS2CPacket {
    private final int playerId;
    private final int state;

    public SyncPlayerDropStateS2CPacket(int playerId, int state) {
        this.playerId = playerId;
        this.state = state;
    }

    public SyncPlayerDropStateS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.state = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeInt(this.state);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.setPlayerState(this.playerId, this.state));
    }
}
