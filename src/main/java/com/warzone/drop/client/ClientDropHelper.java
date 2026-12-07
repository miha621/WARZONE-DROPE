package com.warzone.drop.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class ClientDropHelper {
    public static void openControlScreen(BlockPos origin) {
        Minecraft.getInstance().setScreen(new FlightControlScreen(origin));
    }

    public static void openZoneScreen(BlockPos origin) {
        Minecraft.getInstance().setScreen(new ZoneControlScreen(origin));
    }

    public static void openTeamScreen(BlockPos origin) {
        Minecraft.getInstance().setScreen(new TeamControlScreen(origin));
    }

    public static void openBuyScreen() {
        Minecraft.getInstance().setScreen(new BuyStationScreen());
    }

    public static void openTestScreen() {
        Minecraft.getInstance().setScreen(new CutsceneTestScreen());
    }

    public static void openGulagScreen(BlockPos origin) {
        Minecraft.getInstance().setScreen(new GulagControlScreen(origin));
    }
}
