package com.warzone.drop.client;

import com.warzone.drop.client.tablet.DropTabletAnimHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;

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

    public static void triggerUavScan(InteractionHand hand) {
        DropTabletAnimHandler.triggerUavScanAnimation(hand);
    }

    public static void playCutsceneSound(ResourceLocation soundId, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() != null) {
            mc.getSoundManager().play(new SimpleSoundInstance(
                    soundId,
                    SoundSource.MASTER,
                    volume,
                    pitch,
                    SoundInstance.createUnseededRandom(),
                    false,
                    0,
                    SoundInstance.Attenuation.NONE,
                    0.0D, 0.0D, 0.0D,
                    true
            ));
        }
    }
}
