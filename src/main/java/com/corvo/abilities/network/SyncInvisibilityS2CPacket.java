package com.corvo.abilities.network;

import com.corvo.abilities.client.ClientAbilityState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncInvisibilityS2CPacket {
    private final int playerId;
    private final boolean invisible;

    public SyncInvisibilityS2CPacket(int playerId, boolean invisible) {
        this.playerId = playerId;
        this.invisible = invisible;
    }

    public SyncInvisibilityS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.invisible = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeBoolean(this.invisible);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientAbilityState.handleInvisibilitySync(this.playerId, this.invisible)
        );
    }
}
