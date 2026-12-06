package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPingS2CPacket {
    private final String ownerName;
    private final double x, y, z;

    public SyncPingS2CPacket(String ownerName, double x, double y, double z) {
        this.ownerName = ownerName;
        this.x = x; this.y = y; this.z = z;
    }

    public SyncPingS2CPacket(FriendlyByteBuf buf) {
        this.ownerName = buf.readUtf(48);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(ownerName, 48);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.addPing(ownerName, x, y, z));
    }
}
