package com.warzone.drop.client;

import com.warzone.drop.WarzoneDropMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModKeyBindings {
    public static final KeyMapping WATCH_INSPECT_KEY = new KeyMapping(
            "key.warzonedrop.watch_inspect",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_B,
            "key.category.warzonedrop"
    );

    public static final KeyMapping SELF_REVIVE_KEY = new KeyMapping(
            "key.warzonedrop.self_revive",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            "key.category.warzonedrop"
    );

    public static final KeyMapping REVIVE_ALLY_KEY = new KeyMapping(
            "key.warzonedrop.revive_ally",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F,
            "key.category.warzonedrop"
    );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(WATCH_INSPECT_KEY);
        event.register(SELF_REVIVE_KEY);
        event.register(REVIVE_ALLY_KEY);
    }
}
