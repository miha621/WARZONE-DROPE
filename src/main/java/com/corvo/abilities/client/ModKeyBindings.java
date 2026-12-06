package com.corvo.abilities.client;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ModKeyBindings {
    public static final String CATEGORY = "key.category.corvoabilities";

    public static final KeyMapping BLINK_KEY = new KeyMapping(
            "key.corvoabilities.blink",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            CATEGORY
    );

    public static final KeyMapping DARK_VISION_KEY = new KeyMapping(
            "key.corvoabilities.dark_vision",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            CATEGORY
    );

    public static final KeyMapping INVISIBILITY_KEY = new KeyMapping(
            "key.corvoabilities.invisibility",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_C,
            CATEGORY
    );

    public static final KeyMapping MORPH_MENU_KEY = new KeyMapping(
            "key.corvoabilities.morph_menu",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_M,
            CATEGORY
    );

    public static final KeyMapping MASK_ZOOM_KEY = new KeyMapping(
            "key.corvoabilities.mask_zoom",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            CATEGORY
    );

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(BLINK_KEY);
        event.register(DARK_VISION_KEY);
        event.register(INVISIBILITY_KEY);
        event.register(MORPH_MENU_KEY);
        event.register(MASK_ZOOM_KEY);
    }
}
