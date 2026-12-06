package com.warzone.drop.network;

import com.warzone.drop.command.ModCommands;
import com.warzone.drop.data.TeamManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class TeamActionC2SPacket {
    public static final int ACT_JOIN_TEAM = 0;
    public static final int ACT_SET_MAX_SIZE = 1;
    public static final int ACT_AUTO_ASSIGN = 2;
    public static final int ACT_CLEAR_TEAMS = 3;
    public static final int ACT_SET_LIVES = 4;
    public static final int ACT_TEST_EXTRACTION = 5;
    public static final int ACT_TOGGLE_REVEAL = 6;
    public static final int ACT_SET_REVEAL_INTERVAL = 7;
    public static final int ACT_TEST_REVEAL = 8;

    private final int action;
    private final int value;

    public TeamActionC2SPacket(int action, int value) { this.action = action; this.value = value; }
    public TeamActionC2SPacket(FriendlyByteBuf buf) { this.action = buf.readInt(); this.value = buf.readInt(); }
    public void toBytes(FriendlyByteBuf buf) { buf.writeInt(action); buf.writeInt(value); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        switch (action) {
            case ACT_JOIN_TEAM -> TeamManager.joinTeam(sp, value);
            case ACT_SET_MAX_SIZE -> TeamManager.setMaxTeamSize(sp.serverLevel(), value);
            case ACT_AUTO_ASSIGN -> TeamManager.autoAssignAll(sp.serverLevel());
            case ACT_CLEAR_TEAMS -> TeamManager.clearAllTeams(sp.serverLevel());
            case ACT_SET_LIVES -> TeamManager.setMaxLivesPerPlayer(sp.serverLevel(), value);
            case ACT_TEST_EXTRACTION -> ModCommands.launchExtractionForPlayerTeam(sp);
            case ACT_TOGGLE_REVEAL -> TeamManager.setTeamRevealEnabled(sp.serverLevel(), !TeamManager.teamRevealEnabled);
            case ACT_SET_REVEAL_INTERVAL -> TeamManager.setTeamRevealInterval(sp.serverLevel(), value);
            case ACT_TEST_REVEAL -> TeamManager.triggerTeamRevealNow(sp.serverLevel());
            default -> {}
        }
    }
}
