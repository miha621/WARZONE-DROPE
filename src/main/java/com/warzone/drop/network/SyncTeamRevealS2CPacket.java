package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncTeamRevealS2CPacket {
    private final int ticksLeft;
    private final List<UUID> uuids;
    private final List<Float> xs, ys, zs;
    private final List<Integer> teams;

    public SyncTeamRevealS2CPacket(int ticksLeft, List<UUID> uuids, List<Float> xs, List<Float> ys, List<Float> zs, List<Integer> teams) {
        this.ticksLeft = ticksLeft;
        this.uuids = uuids;
        this.xs = xs; this.ys = ys; this.zs = zs;
        this.teams = teams;
    }

    public SyncTeamRevealS2CPacket(FriendlyByteBuf buf) {
        this.ticksLeft = buf.readInt();
        int n = buf.readInt();
        this.uuids = new ArrayList<>(n);
        this.xs = new ArrayList<>(n);
        this.ys = new ArrayList<>(n);
        this.zs = new ArrayList<>(n);
        this.teams = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            this.uuids.add(buf.readUUID());
            this.xs.add(buf.readFloat());
            this.ys.add(buf.readFloat());
            this.zs.add(buf.readFloat());
            this.teams.add(buf.readInt());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(ticksLeft);
        int n = uuids.size();
        buf.writeInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeUUID(uuids.get(i));
            buf.writeFloat(xs.get(i));
            buf.writeFloat(ys.get(i));
            buf.writeFloat(zs.get(i));
            buf.writeInt(teams.get(i));
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateTeamReveal(ticksLeft, uuids, xs, ys, zs, teams));
    }
}
