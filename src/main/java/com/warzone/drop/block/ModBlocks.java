package com.warzone.drop.block;

import com.warzone.drop.WarzoneDropMod;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WarzoneDropMod.MOD_ID);

    public static final RegistryObject<Block> DROP_CONSOLE =
            BLOCKS.register("drop_console", DropConsoleBlock::new);

    public static final RegistryObject<Block> ZONE_GENERATOR =
            BLOCKS.register("zone_generator", ZoneGeneratorBlock::new);

    public static final RegistryObject<Block> BUY_STATION =
            BLOCKS.register("buy_station", BuyStationBlock::new);

    public static final RegistryObject<Block> GULAG_CONSOLE =
            BLOCKS.register("gulag_console", GulagConsoleBlock::new);

    public static final RegistryObject<Block> SUPPLY_BOX =
            BLOCKS.register("supply_box", SupplyBoxBlock::new);

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
