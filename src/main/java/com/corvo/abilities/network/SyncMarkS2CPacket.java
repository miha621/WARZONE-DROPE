package com.corvo.abilities.network;

import com.corvo.abilities.client.ClientAbilityState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMarkS2CPacket {
    private final int playerId;
    private final boolean hasMark;
    private final boolean playRevealAnim;

    public SyncMarkS2CPacket(int playerId, boolean hasMark, boolean playRevealAnim) {
        this.playerId = playerId;
        this.hasMark = hasMark;
        this.playRevealAnim = playRevealAnim;
    }

    public SyncMarkS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.hasMark = buf.readBoolean();
        this.playRevealAnim = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeBoolean(this.hasMark);
        buf.writeBoolean(this.playRevealAnim);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientAbilityState.handleMarkSync(this.playerId, this.hasMark, this.playRevealAnim)
        );
    }
}
