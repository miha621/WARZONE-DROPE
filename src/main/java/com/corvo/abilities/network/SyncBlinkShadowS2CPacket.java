package com.corvo.abilities.network;

import com.corvo.abilities.client.ClientAbilityState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncBlinkShadowS2CPacket {
    private final int playerId;
    private final int shadowTicks;

    public SyncBlinkShadowS2CPacket(int playerId, int shadowTicks) {
        this.playerId = playerId;
        this.shadowTicks = shadowTicks;
    }

    public SyncBlinkShadowS2CPacket(FriendlyByteBuf buf) {
        this.playerId = buf.readInt();
        this.shadowTicks = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.playerId);
        buf.writeInt(this.shadowTicks);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientAbilityState.handleBlinkShadowSync(this.playerId, this.shadowTicks)
        );
    }
}
