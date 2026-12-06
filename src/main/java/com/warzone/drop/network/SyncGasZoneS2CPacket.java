package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncGasZoneS2CPacket {
    private final boolean active;
    private final double centerX, centerZ;
    private final float currentRadius, targetRadius;
    private final int stage, totalStages;
    private final boolean shrinking;
    private final int timerTicks;
    private final float baseDamage;

    public SyncGasZoneS2CPacket(boolean active, double centerX, double centerZ,
                                float currentRadius, float targetRadius,
                                int stage, int totalStages, boolean shrinking,
                                int timerTicks, float baseDamage) {
        this.active = active;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.currentRadius = currentRadius;
        this.targetRadius = targetRadius;
        this.stage = stage;
        this.totalStages = totalStages;
        this.shrinking = shrinking;
        this.timerTicks = timerTicks;
        this.baseDamage = baseDamage;
    }

    public SyncGasZoneS2CPacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
        this.centerX = buf.readDouble();
        this.centerZ = buf.readDouble();
        this.currentRadius = buf.readFloat();
        this.targetRadius = buf.readFloat();
        this.stage = buf.readInt();
        this.totalStages = buf.readInt();
        this.shrinking = buf.readBoolean();
        this.timerTicks = buf.readInt();
        this.baseDamage = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeDouble(centerX);
        buf.writeDouble(centerZ);
        buf.writeFloat(currentRadius);
        buf.writeFloat(targetRadius);
        buf.writeInt(stage);
        buf.writeInt(totalStages);
        buf.writeBoolean(shrinking);
        buf.writeInt(timerTicks);
        buf.writeFloat(baseDamage);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateGasZone(active, centerX, centerZ, currentRadius, targetRadius,
                        stage, totalStages, shrinking, timerTicks, baseDamage));
    }
}
