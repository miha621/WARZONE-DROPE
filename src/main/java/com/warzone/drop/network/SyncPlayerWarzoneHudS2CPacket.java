package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncPlayerWarzoneHudS2CPacket {
    private final int armorPoints;
    private final int uavTicks;

    public SyncPlayerWarzoneHudS2CPacket(int armorPoints, int uavTicks) {
        this.armorPoints = armorPoints;
        this.uavTicks = uavTicks;
    }

    public SyncPlayerWarzoneHudS2CPacket(FriendlyByteBuf buf) {
        this.armorPoints = buf.readInt();
        this.uavTicks = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(armorPoints);
        buf.writeInt(uavTicks);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updatePlayerWarzoneHud(armorPoints, uavTicks));
    }
}
