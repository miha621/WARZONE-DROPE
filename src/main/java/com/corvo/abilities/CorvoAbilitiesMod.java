package com.corvo.abilities;

import com.corvo.abilities.item.ModItems;
import com.corvo.abilities.network.ModMessages;
import com.corvo.abilities.sound.ModSounds;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(CorvoAbilitiesMod.MOD_ID)
public class CorvoAbilitiesMod {
    public static final String MOD_ID = "corvoabilities";

    public CorvoAbilitiesMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.register(modEventBus);
        ModItems.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.CORVO_MASK);
            event.accept(ModItems.CORVO_CHESTPLATE);
            event.accept(ModItems.CORVO_LEGGINGS);
            event.accept(ModItems.CORVO_BOOTS);
        }
    }
}
