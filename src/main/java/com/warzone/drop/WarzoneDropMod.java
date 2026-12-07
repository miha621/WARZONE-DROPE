package com.warzone.drop;

import com.warzone.drop.block.ModBlocks;
import com.warzone.drop.entity.GulagBossEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.ModCreativeTabs;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.sound.ModSounds;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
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
        ModCreativeTabs.register(modEventBus);
        ModEntities.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerAttributes);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModMessages::register);
    }

    private void registerAttributes(final EntityAttributeCreationEvent event) {
        event.put(ModEntities.GULAG_BOSS.get(), GulagBossEntity.createAttributes().build());
    }
}
