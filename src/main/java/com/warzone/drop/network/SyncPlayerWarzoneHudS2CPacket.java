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
    private final int selfRevivesLeft;
    private final int buybacksLeft;

    public SyncPlayerWarzoneHudS2CPacket(int armorPoints, int uavTicks, int selfRevivesLeft, int buybacksLeft) {
        this.armorPoints = armorPoints;
        this.uavTicks = uavTicks;
        this.selfRevivesLeft = selfRevivesLeft;
        this.buybacksLeft = buybacksLeft;
    }

    public SyncPlayerWarzoneHudS2CPacket(FriendlyByteBuf buf) {
        this.armorPoints = buf.readInt();
        this.uavTicks = buf.readInt();
        this.selfRevivesLeft = buf.readInt();
        this.buybacksLeft = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(armorPoints);
        buf.writeInt(uavTicks);
        buf.writeInt(selfRevivesLeft);
        buf.writeInt(buybacksLeft);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updatePlayerWarzoneHud(armorPoints, uavTicks, selfRevivesLeft, buybacksLeft));
    }
}
