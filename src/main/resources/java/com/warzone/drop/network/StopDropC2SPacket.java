package com.warzone.drop.network;

import com.warzone.drop.data.DropManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class StopDropC2SPacket {
    public StopDropC2SPacket() {}
    public StopDropC2SPacket(FriendlyByteBuf buf) {}
    public void toBytes(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) {
            DropManager.stopActiveDrop(sp.serverLevel());
        }
    }
}
