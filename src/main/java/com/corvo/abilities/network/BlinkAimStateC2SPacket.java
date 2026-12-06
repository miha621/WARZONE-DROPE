package com.corvo.abilities.network;

import com.corvo.abilities.data.CorvoData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class BlinkAimStateC2SPacket {
    private final boolean aiming;

    public BlinkAimStateC2SPacket(boolean aiming) {
        this.aiming = aiming;
    }

    public BlinkAimStateC2SPacket(FriendlyByteBuf buf) {
        this.aiming = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.aiming);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player == null) return;
        CorvoData.setBlinkAiming(player, this.aiming && CorvoData.hasMark(player));
    }
}
