package com.warzone.drop.network;

import com.warzone.drop.sound.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlacePingC2SPacket {
    private final double x, y, z;

    public PlacePingC2SPacket(double x, double y, double z) {
        this.x = x; this.y = y; this.z = z;
    }

    public PlacePingC2SPacket(FriendlyByteBuf buf) {
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        SyncPingS2CPacket pkt = new SyncPingS2CPacket(sp.getDisplayName().getString(), x, y, z);
        for (ServerPlayer p : sp.serverLevel().players()) {
            ModMessages.sendToPlayer(pkt, p);
            p.playNotifySound(ModSounds.PING_MARK.get(), SoundSource.PLAYERS, 0.7F, 1.45F);
        }
    }
}
