package com.warzone.drop.item;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WarzoneDropMod.MOD_ID);

    public static final RegistryObject<Item> DROP_CONSOLE_ITEM =
            ITEMS.register("drop_console", () -> new BlockItem(ModBlocks.DROP_CONSOLE.get(),
                    new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> DROP_TABLET =
            ITEMS.register("drop_tablet", DropTabletItem::new);

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
