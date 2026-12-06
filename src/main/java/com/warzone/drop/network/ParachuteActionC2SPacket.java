package com.warzone.drop.network;

import com.warzone.drop.data.DropManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ParachuteActionC2SPacket {
    private final boolean deploy;

    public ParachuteActionC2SPacket(boolean deploy) {
        this.deploy = deploy;
    }

    public ParachuteActionC2SPacket(FriendlyByteBuf buf) {
        this.deploy = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.deploy);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) {
            DropManager.setParachuteState(sp, this.deploy);
        }
    }
}
