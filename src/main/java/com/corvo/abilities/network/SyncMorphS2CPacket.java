package com.corvo.abilities.network;

import com.corvo.abilities.client.ClientAbilityState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMorphS2CPacket {
    private final int playerId;
    private final String entityId;

    public SyncMorphS2CPacket(int playerId, String entityId) {
        this.playerId = playerId;
        this.entityId = entityId == null ? "" : entityId;
    }

    public SyncMorphS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.entityId = buf.readUtf(128);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeUtf(this.entityId, 128);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientAbilityState.handleMorphSync(this.playerId, this.entityId)
        );
    }
}
