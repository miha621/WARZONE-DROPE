package com.warzone.drop.sound;

import com.warzone.drop.WarzoneDropMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, WarzoneDropMod.MOD_ID);

    public static final RegistryObject<SoundEvent> ENGINE_ROAR = register("engine_roar");
    public static final RegistryObject<SoundEvent> PROP_PULSE = register("prop_pulse");
    public static final RegistryObject<SoundEvent> RAMP_OPEN = register("ramp_open");
    public static final RegistryObject<SoundEvent> RED_BEEP = register("red_beep");
    public static final RegistryObject<SoundEvent> GREEN_HORN = register("green_horn");
    public static final RegistryObject<SoundEvent> JUMP_WHOOSH = register("jump_whoosh");
    public static final RegistryObject<SoundEvent> CHUTE_OPEN = register("chute_open");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(WarzoneDropMod.MOD_ID, name)));
    }

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
