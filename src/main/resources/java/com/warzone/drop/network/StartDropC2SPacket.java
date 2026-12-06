package com.warzone.drop.network;

import com.warzone.drop.data.DropManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StartDropC2SPacket {
    private final double startX, startZ, endX, endZ, altitudeY;
    private final float speed;
    private final int targetMode;
    private final boolean autoParachute;
    private final boolean fullIntroSequence;
    private final int boardingSeconds;

    public StartDropC2SPacket(double startX, double startZ, double endX, double endZ,
                              double altitudeY, float speed, int targetMode, boolean autoParachute,
                              boolean fullIntroSequence, int boardingSeconds) {
        this.startX = startX;
        this.startZ = startZ;
        this.endX = endX;
        this.endZ = endZ;
        this.altitudeY = altitudeY;
        this.speed = speed;
        this.targetMode = targetMode;
        this.autoParachute = autoParachute;
        this.fullIntroSequence = fullIntroSequence;
        this.boardingSeconds = boardingSeconds;
    }

    public StartDropC2SPacket(FriendlyByteBuf buf) {
        this.startX = buf.readDouble();
        this.startZ = buf.readDouble();
        this.endX = buf.readDouble();
        this.endZ = buf.readDouble();
        this.altitudeY = buf.readDouble();
        this.speed = buf.readFloat();
        this.targetMode = buf.readInt();
        this.autoParachute = buf.readBoolean();
        this.fullIntroSequence = buf.readBoolean();
        this.boardingSeconds = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(startX);
        buf.writeDouble(startZ);
        buf.writeDouble(endX);
        buf.writeDouble(endZ);
        buf.writeDouble(altitudeY);
        buf.writeFloat(speed);
        buf.writeInt(targetMode);
        buf.writeBoolean(autoParachute);
        buf.writeBoolean(fullIntroSequence);
        buf.writeInt(boardingSeconds);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        DropManager.startDropSequence(sp, startX, startZ, endX, endZ, altitudeY, speed,
                targetMode, autoParachute, fullIntroSequence, boardingSeconds);
    }
}
