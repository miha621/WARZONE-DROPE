package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncDownedStateS2CPacket {
    private final int playerId;
    private final boolean downed;
    private final int bleedoutTicks;
    private final int reviveTicks;
    private final boolean selfReviving;
    private final boolean beingRevivedByAlly;

    public SyncDownedStateS2CPacket(int playerId, boolean downed, int bleedoutTicks,
                                    int reviveTicks, boolean selfReviving, boolean beingRevivedByAlly) {
        this.playerId = playerId;
        this.downed = downed;
        this.bleedoutTicks = bleedoutTicks;
        this.reviveTicks = reviveTicks;
        this.selfReviving = selfReviving;
        this.beingRevivedByAlly = beingRevivedByAlly;
    }

    public SyncDownedStateS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.downed = buf.readBoolean();
        this.bleedoutTicks = buf.readInt();
        this.reviveTicks = buf.readInt();
        this.selfReviving = buf.readBoolean();
        this.beingRevivedByAlly = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(playerId);
        buf.writeBoolean(downed);
        buf.writeInt(bleedoutTicks);
        buf.writeInt(reviveTicks);
        buf.writeBoolean(selfReviving);
        buf.writeBoolean(beingRevivedByAlly);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateDownedState(playerId, downed, bleedoutTicks, reviveTicks, selfReviving, beingRevivedByAlly));
    }
}
