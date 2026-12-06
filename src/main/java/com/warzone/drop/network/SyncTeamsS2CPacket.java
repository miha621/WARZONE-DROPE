package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public class SyncTeamsS2CPacket {
    private final int maxTeamSize;
    private final int maxLivesPerPlayer;
    private final boolean matchActive;
    private final boolean teamRevealEnabled;
    private final int teamRevealIntervalSec;
    private final Map<UUID, Integer> teams;
    private final Map<UUID, String> names;
    private final Map<UUID, Integer> lives;
    private final Map<UUID, Integer> kills;
    private final Set<UUID> spectators;

    public SyncTeamsS2CPacket(int maxTeamSize, int maxLivesPerPlayer, boolean matchActive,
                              boolean teamRevealEnabled, int teamRevealIntervalSec,
                              Map<UUID, Integer> teams, Map<UUID, String> names,
                              Map<UUID, Integer> lives, Map<UUID, Integer> kills, Set<UUID> spectators) {
        this.maxTeamSize = maxTeamSize;
        this.maxLivesPerPlayer = maxLivesPerPlayer;
        this.matchActive = matchActive;
        this.teamRevealEnabled = teamRevealEnabled;
        this.teamRevealIntervalSec = teamRevealIntervalSec;
        this.teams = new HashMap<>(teams);
        this.names = new HashMap<>(names);
        this.lives = new HashMap<>(lives);
        this.kills = new HashMap<>(kills);
        this.spectators = new HashSet<>(spectators);
    }

    public SyncTeamsS2CPacket(FriendlyByteBuf buf) {
        this.maxTeamSize = buf.readInt();
        this.maxLivesPerPlayer = buf.readInt();
        this.matchActive = buf.readBoolean();
        this.teamRevealEnabled = buf.readBoolean();
        this.teamRevealIntervalSec = buf.readInt();

        int nTeams = buf.readInt();
        this.teams = new HashMap<>(nTeams);
        for (int i = 0; i < nTeams; i++) this.teams.put(buf.readUUID(), buf.readInt());

        int nNames = buf.readInt();
        this.names = new HashMap<>(nNames);
        for (int i = 0; i < nNames; i++) this.names.put(buf.readUUID(), buf.readUtf(48));

        int nLives = buf.readInt();
        this.lives = new HashMap<>(nLives);
        for (int i = 0; i < nLives; i++) this.lives.put(buf.readUUID(), buf.readInt());

        int nKills = buf.readInt();
        this.kills = new HashMap<>(nKills);
        for (int i = 0; i < nKills; i++) this.kills.put(buf.readUUID(), buf.readInt());

        int nSpec = buf.readInt();
        this.spectators = new HashSet<>(nSpec);
        for (int i = 0; i < nSpec; i++) this.spectators.add(buf.readUUID());
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(maxTeamSize);
        buf.writeInt(maxLivesPerPlayer);
        buf.writeBoolean(matchActive);
        buf.writeBoolean(teamRevealEnabled);
        buf.writeInt(teamRevealIntervalSec);

        buf.writeInt(teams.size());
        for (Map.Entry<UUID, Integer> e : teams.entrySet()) { buf.writeUUID(e.getKey()); buf.writeInt(e.getValue()); }

        buf.writeInt(names.size());
        for (Map.Entry<UUID, String> e : names.entrySet()) { buf.writeUUID(e.getKey()); buf.writeUtf(e.getValue(), 48); }

        buf.writeInt(lives.size());
        for (Map.Entry<UUID, Integer> e : lives.entrySet()) { buf.writeUUID(e.getKey()); buf.writeInt(e.getValue()); }

        buf.writeInt(kills.size());
        for (Map.Entry<UUID, Integer> e : kills.entrySet()) { buf.writeUUID(e.getKey()); buf.writeInt(e.getValue()); }

        buf.writeInt(spectators.size());
        for (UUID u : spectators) buf.writeUUID(u);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateTeams(maxTeamSize, maxLivesPerPlayer, matchActive,
                        teamRevealEnabled, teamRevealIntervalSec, teams, names, lives, kills, spectators));
    }
}
