package com.warzone.drop.network;

import com.warzone.drop.data.WarzonePlayerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ReviveAllyC2SPacket {
    private final boolean active;

    public ReviveAllyC2SPacket(boolean active) { this.active = active; }
    public ReviveAllyC2SPacket(FriendlyByteBuf buf) { this.active = buf.readBoolean(); }
    public void toBytes(FriendlyByteBuf buf) { buf.writeBoolean(active); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) WarzonePlayerData.setAllyReviving(sp, active);
    }
}
