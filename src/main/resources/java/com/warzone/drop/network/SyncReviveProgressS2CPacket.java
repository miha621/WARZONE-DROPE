package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncReviveProgressS2CPacket {
    private final boolean active;
    private final String targetName;
    private final int ticks;

    public SyncReviveProgressS2CPacket(boolean active, String targetName, int ticks) {
        this.active = active; this.targetName = targetName; this.ticks = ticks;
    }

    public SyncReviveProgressS2CPacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
        this.targetName = buf.readUtf(48);
        this.ticks = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeUtf(targetName, 48);
        buf.writeInt(ticks);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateRevivingAllyHud(active, targetName, ticks));
    }
}
