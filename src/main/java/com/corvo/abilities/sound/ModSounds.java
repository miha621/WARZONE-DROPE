package com.corvo.abilities.sound;

import com.corvo.abilities.CorvoAbilitiesMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, CorvoAbilitiesMod.MOD_ID);

    public static final RegistryObject<SoundEvent> BLINK = registerSound("blink");
    public static final RegistryObject<SoundEvent> BLINK_CHARGE = registerSound("blink_charge");
    public static final RegistryObject<SoundEvent> MARK_RECEIVE = registerSound("mark_receive");
    public static final RegistryObject<SoundEvent> DARK_VISION_ON = registerSound("dark_vision_on");
    public static final RegistryObject<SoundEvent> DARK_VISION_OFF = registerSound("dark_vision_off");
    public static final RegistryObject<SoundEvent> DOUBLE_JUMP = registerSound("double_jump");
    public static final RegistryObject<SoundEvent> INVISIBILITY_ON = registerSound("invisibility_on");
    public static final RegistryObject<SoundEvent> INVISIBILITY_OFF = registerSound("invisibility_off");
    public static final RegistryObject<SoundEvent> MORPH = registerSound("morph");
    public static final RegistryObject<SoundEvent> MASK_LENS_OPEN = registerSound("mask_lens_open");
    public static final RegistryObject<SoundEvent> MASK_LENS_CLOSE = registerSound("mask_lens_close");
    public static final RegistryObject<SoundEvent> MASK_LENS_CLICK = registerSound("mask_lens_click");

    private static RegistryObject<SoundEvent> registerSound(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(CorvoAbilitiesMod.MOD_ID, name)));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
