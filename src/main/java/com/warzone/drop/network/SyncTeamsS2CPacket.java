package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncTeamsS2CPacket {
    private final int maxTeamSize;
    private final boolean friendlyFire;
    private final Map<UUID, Integer> teams;

    public SyncTeamsS2CPacket(int maxTeamSize, boolean friendlyFire, Map<UUID, Integer> teams) {
        this.maxTeamSize = maxTeamSize;
        this.friendlyFire = friendlyFire;
        this.teams = new HashMap<>(teams);
    }

    public SyncTeamsS2CPacket(FriendlyByteBuf buf) {
        this.maxTeamSize = buf.readInt();
        this.friendlyFire = buf.readBoolean();
        int n = buf.readInt();
        this.teams = new HashMap<>(n);
        for (int i = 0; i < n; i++) {
            this.teams.put(buf.readUUID(), buf.readInt());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(maxTeamSize);
        buf.writeBoolean(friendlyFire);
        buf.writeInt(teams.size());
        for (Map.Entry<UUID, Integer> e : teams.entrySet()) {
            buf.writeUUID(e.getKey());
            buf.writeInt(e.getValue());
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateTeams(maxTeamSize, friendlyFire, teams));
    }
}
