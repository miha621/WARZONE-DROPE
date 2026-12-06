package com.warzone.drop.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

public class ClientDropHelper {
    public static void openControlScreen(BlockPos origin) {
        Minecraft.getInstance().setScreen(new FlightControlScreen(origin));
    }
}
