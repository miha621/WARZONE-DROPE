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
    public static final RegistryObject<SoundEvent> CABIN_HUM = register("cabin_hum");
    public static final RegistryObject<SoundEvent> GAS_MASK_ON = register("gas_mask_on");
    public static final RegistryObject<SoundEvent> GAS_MASK_OFF = register("gas_mask_off");
    public static final RegistryObject<SoundEvent> HELI_ROTOR = register("heli_rotor");
    public static final RegistryObject<SoundEvent> VICTORY_FANFARE = register("victory_fanfare");
    public static final RegistryObject<SoundEvent> PROP_PULSE = register("prop_pulse");
    public static final RegistryObject<SoundEvent> RAMP_OPEN = register("ramp_open");
    public static final RegistryObject<SoundEvent> RED_BEEP = register("red_beep");
    public static final RegistryObject<SoundEvent> GREEN_HORN = register("green_horn");
    public static final RegistryObject<SoundEvent> JUMP_WHOOSH = register("jump_whoosh");
    public static final RegistryObject<SoundEvent> CHUTE_OPEN = register("chute_open");
    public static final RegistryObject<SoundEvent> MISSILE_LAUNCH = register("missile_launch");
    public static final RegistryObject<SoundEvent> MISSILE_EXPLODE = register("missile_explode");
    public static final RegistryObject<SoundEvent> GAS_HISS = register("gas_hiss");
    public static final RegistryObject<SoundEvent> FILTER_BREAK = register("filter_break");
    public static final RegistryObject<SoundEvent> FILTER_REPLACE = register("filter_replace");
    public static final RegistryObject<SoundEvent> PLATE_INSERT = register("plate_insert");
    public static final RegistryObject<SoundEvent> UAV_ONLINE = register("uav_online");
    public static final RegistryObject<SoundEvent> PING_MARK = register("ping_mark");
    public static final RegistryObject<SoundEvent> BUY_CONFIRM = register("buy_confirm");
    public static final RegistryObject<SoundEvent> SELF_REVIVE_USE = register("self_revive_use");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(WarzoneDropMod.MOD_ID, name)));
    }

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
