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
    private final float currentRadius, startRadius, targetRadius;
    private final int stage, totalStages;
    private final boolean shrinking;
    private final boolean finished;
    private final int timerTicks, maxTicks;
    private final float baseDamage;

    public SyncGasZoneS2CPacket(boolean active, double centerX, double centerZ,
                                float currentRadius, float startRadius, float targetRadius,
                                int stage, int totalStages, boolean shrinking, boolean finished,
                                int timerTicks, int maxTicks, float baseDamage) {
        this.active = active;
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.currentRadius = currentRadius;
        this.startRadius = startRadius;
        this.targetRadius = targetRadius;
        this.stage = stage;
        this.totalStages = totalStages;
        this.shrinking = shrinking;
        this.finished = finished;
        this.timerTicks = timerTicks;
        this.maxTicks = Math.max(1, maxTicks);
        this.baseDamage = baseDamage;
    }

    public SyncGasZoneS2CPacket(FriendlyByteBuf buf) {
        this.active = buf.readBoolean();
        this.centerX = buf.readDouble();
        this.centerZ = buf.readDouble();
        this.currentRadius = buf.readFloat();
        this.startRadius = buf.readFloat();
        this.targetRadius = buf.readFloat();
        this.stage = buf.readInt();
        this.totalStages = buf.readInt();
        this.shrinking = buf.readBoolean();
        this.finished = buf.readBoolean();
        this.timerTicks = buf.readInt();
        this.maxTicks = Math.max(1, buf.readInt());
        this.baseDamage = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(active);
        buf.writeDouble(centerX);
        buf.writeDouble(centerZ);
        buf.writeFloat(currentRadius);
        buf.writeFloat(startRadius);
        buf.writeFloat(targetRadius);
        buf.writeInt(stage);
        buf.writeInt(totalStages);
        buf.writeBoolean(shrinking);
        buf.writeBoolean(finished);
        buf.writeInt(timerTicks);
        buf.writeInt(maxTicks);
        buf.writeFloat(baseDamage);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateGasZone(active, centerX, centerZ, currentRadius, startRadius, targetRadius,
                        stage, totalStages, shrinking, finished, timerTicks, maxTicks, baseDamage));
    }
}
