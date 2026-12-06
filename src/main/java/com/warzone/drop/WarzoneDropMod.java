package com.warzone.drop;

import com.warzone.drop.block.ModBlocks;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WarzoneDropMod.MOD_ID)
public class WarzoneDropMod {
    public static final String MOD_ID = "warzonedrop";

    public WarzoneDropMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModSounds.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModEntities.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::addCreative);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS || event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ModItems.DROP_CONSOLE_ITEM);
            event.accept(ModItems.ZONE_GENERATOR_ITEM);
            event.accept(ModItems.BUY_STATION_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT || event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.DROP_TABLET);
            event.accept(ModItems.GAS_MASK);
            event.accept(ModItems.GAS_FILTER);
            event.accept(ModItems.ARMOR_PLATE);
            event.accept(ModItems.UAV_TABLET);
            event.accept(ModItems.LOADOUT_MARKER);
            event.accept(ModItems.SELF_REVIVE);
            event.accept(ModItems.WARZONE_CASH);
        }
    }
}
