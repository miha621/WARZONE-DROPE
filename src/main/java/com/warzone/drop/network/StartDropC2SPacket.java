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

    public StartDropC2SPacket(double startX, double startZ, double endX, double endZ,
                              double altitudeY, float speed, int targetMode, boolean autoParachute) {
        this.startX = startX;
        this.startZ = startZ;
        this.endX = endX;
        this.endZ = endZ;
        this.altitudeY = altitudeY;
        this.speed = speed;
        this.targetMode = targetMode;
        this.autoParachute = autoParachute;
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
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.startX);
        buf.writeDouble(this.startZ);
        buf.writeDouble(this.endX);
        buf.writeDouble(this.endZ);
        buf.writeDouble(this.altitudeY);
        buf.writeFloat(this.speed);
        buf.writeInt(this.targetMode);
        buf.writeBoolean(this.autoParachute);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        DropManager.startDropSequence(sp, startX, startZ, endX, endZ, altitudeY, speed, targetMode, autoParachute);
    }
}
