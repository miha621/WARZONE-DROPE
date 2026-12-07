package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncGulagStateS2CPacket {
    private final int state;
    private final int timerTicks;
    private final int maxTicks;
    private final double arenaX, arenaY, arenaZ;
    private final boolean sideA;
    private final boolean bossMode;
    private final float flagProgress;
    private final String opponentName;
    private final String weaponLabel;

    public SyncGulagStateS2CPacket(int state, int timerTicks, int maxTicks,
                                   double arenaX, double arenaY, double arenaZ,
                                   boolean sideA, boolean bossMode, float flagProgress,
                                   String opponentName, String weaponLabel) {
        this.state = state;
        this.timerTicks = timerTicks;
        this.maxTicks = Math.max(1, maxTicks);
        this.arenaX = arenaX;
        this.arenaY = arenaY;
        this.arenaZ = arenaZ;
        this.sideA = sideA;
        this.bossMode = bossMode;
        this.flagProgress = flagProgress;
        this.opponentName = opponentName == null ? "" : opponentName;
        this.weaponLabel = weaponLabel == null ? "" : weaponLabel;
    }

    public SyncGulagStateS2CPacket(FriendlyByteBuf buf) {
        this.state = buf.readInt();
        this.timerTicks = buf.readInt();
        this.maxTicks = Math.max(1, buf.readInt());
        this.arenaX = buf.readDouble();
        this.arenaY = buf.readDouble();
        this.arenaZ = buf.readDouble();
        this.sideA = buf.readBoolean();
        this.bossMode = buf.readBoolean();
        this.flagProgress = buf.readFloat();
        this.opponentName = buf.readUtf(64);
        this.weaponLabel = buf.readUtf(96);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(state);
        buf.writeInt(timerTicks);
        buf.writeInt(maxTicks);
        buf.writeDouble(arenaX);
        buf.writeDouble(arenaY);
        buf.writeDouble(arenaZ);
        buf.writeBoolean(sideA);
        buf.writeBoolean(bossMode);
        buf.writeFloat(flagProgress);
        buf.writeUtf(opponentName, 64);
        buf.writeUtf(weaponLabel, 96);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateGulagState(state, timerTicks, maxTicks,
                        arenaX, arenaY, arenaZ, sideA, bossMode, flagProgress, opponentName, weaponLabel));
    }
}
