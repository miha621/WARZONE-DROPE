package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncGasMaskAnimS2CPacket {
    private final boolean puttingOn;

    public SyncGasMaskAnimS2CPacket(boolean puttingOn) { this.puttingOn = puttingOn; }
    public SyncGasMaskAnimS2CPacket(FriendlyByteBuf buf) { this.puttingOn = buf.readBoolean(); }
    public void toBytes(FriendlyByteBuf buf) { buf.writeBoolean(puttingOn); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.triggerGasMaskAnim(puttingOn));
    }
}
