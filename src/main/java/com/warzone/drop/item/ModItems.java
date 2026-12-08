package com.warzone.drop.item;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.block.ModBlocks;
import net.minecraft.world.item.ArmorItem;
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

    public static final RegistryObject<Item> ZONE_GENERATOR_ITEM =
            ITEMS.register("zone_generator", () -> new BlockItem(ModBlocks.ZONE_GENERATOR.get(),
                    new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> BUY_STATION_ITEM =
            ITEMS.register("buy_station", () -> new BlockItem(ModBlocks.BUY_STATION.get(),
                    new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> GULAG_CONSOLE_ITEM =
            ITEMS.register("gulag_console", () -> new BlockItem(ModBlocks.GULAG_CONSOLE.get(),
                    new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<Item> SUPPLY_BOX_ITEM =
            ITEMS.register("supply_box", () -> new SupplyBoxItem(ModBlocks.SUPPLY_BOX.get(), false));

    public static final RegistryObject<Item> SUPPLY_BOX_GOLD_ITEM =
            ITEMS.register("supply_box_gold", () -> new SupplyBoxItem(ModBlocks.SUPPLY_BOX.get(), true));

    public static final RegistryObject<Item> DROP_TABLET =
            ITEMS.register("drop_tablet", DropTabletItem::new);

    public static final RegistryObject<Item> TEST_TABLET =
            ITEMS.register("test_tablet", TestTabletItem::new);

    public static final RegistryObject<Item> GAS_MASK =
            ITEMS.register("gas_mask", GasMaskItem::new);

    public static final RegistryObject<Item> GAS_FILTER =
            ITEMS.register("gas_filter", GasFilterItem::new);

    public static final RegistryObject<Item> ARMOR_PLATE =
            ITEMS.register("armor_plate", ArmorPlateItem::new);

    public static final RegistryObject<Item> UAV_TABLET =
            ITEMS.register("uav_tablet", UavItem::new);

    public static final RegistryObject<Item> LOADOUT_MARKER =
            ITEMS.register("loadout_marker", LoadoutMarkerItem::new);

    public static final RegistryObject<Item> SELF_REVIVE =
            ITEMS.register("self_revive", SelfReviveItem::new);

    public static final RegistryObject<Item> WARZONE_CASH =
            ITEMS.register("warzone_cash", WarzoneCashItem::new);

    // Комплект 3D-брони «Никто»
    public static final RegistryObject<Item> NIKTO_HELMET =
            ITEMS.register("nikto_helmet", () -> new TacticalArmorItem(ModArmorMaterials.NIKTO, ArmorItem.Type.HELMET, TacticalArmorItem.STYLE_NIKTO));
    public static final RegistryObject<Item> NIKTO_CHESTPLATE =
            ITEMS.register("nikto_chestplate", () -> new TacticalArmorItem(ModArmorMaterials.NIKTO, ArmorItem.Type.CHESTPLATE, TacticalArmorItem.STYLE_NIKTO));
    public static final RegistryObject<Item> NIKTO_LEGGINGS =
            ITEMS.register("nikto_leggings", () -> new TacticalArmorItem(ModArmorMaterials.NIKTO, ArmorItem.Type.LEGGINGS, TacticalArmorItem.STYLE_NIKTO));
    public static final RegistryObject<Item> NIKTO_BOOTS =
            ITEMS.register("nikto_boots", () -> new TacticalArmorItem(ModArmorMaterials.NIKTO, ArmorItem.Type.BOOTS, TacticalArmorItem.STYLE_NIKTO));

    // Комплект 3D-брони «Гоуст»
    public static final RegistryObject<Item> GHOST_HELMET =
            ITEMS.register("ghost_helmet", () -> new TacticalArmorItem(ModArmorMaterials.GHOST, ArmorItem.Type.HELMET, TacticalArmorItem.STYLE_GHOST));
    public static final RegistryObject<Item> GHOST_CHESTPLATE =
            ITEMS.register("ghost_chestplate", () -> new TacticalArmorItem(ModArmorMaterials.GHOST, ArmorItem.Type.CHESTPLATE, TacticalArmorItem.STYLE_GHOST));
    public static final RegistryObject<Item> GHOST_LEGGINGS =
            ITEMS.register("ghost_leggings", () -> new TacticalArmorItem(ModArmorMaterials.GHOST, ArmorItem.Type.LEGGINGS, TacticalArmorItem.STYLE_GHOST));
    public static final RegistryObject<Item> GHOST_BOOTS =
            ITEMS.register("ghost_boots", () -> new TacticalArmorItem(ModArmorMaterials.GHOST, ArmorItem.Type.BOOTS, TacticalArmorItem.STYLE_GHOST));

    // Комплект 3D-брони «Зик» (Солдат-защитник)
    public static final RegistryObject<Item> ZIK_HELMET =
            ITEMS.register("zik_helmet", () -> new TacticalArmorItem(ModArmorMaterials.ZIK, ArmorItem.Type.HELMET, TacticalArmorItem.STYLE_ZIK));
    public static final RegistryObject<Item> ZIK_CHESTPLATE =
            ITEMS.register("zik_chestplate", () -> new TacticalArmorItem(ModArmorMaterials.ZIK, ArmorItem.Type.CHESTPLATE, TacticalArmorItem.STYLE_ZIK));
    public static final RegistryObject<Item> ZIK_LEGGINGS =
            ITEMS.register("zik_leggings", () -> new TacticalArmorItem(ModArmorMaterials.ZIK, ArmorItem.Type.LEGGINGS, TacticalArmorItem.STYLE_ZIK));
    public static final RegistryObject<Item> ZIK_BOOTS =
            ITEMS.register("zik_boots", () -> new TacticalArmorItem(ModArmorMaterials.ZIK, ArmorItem.Type.BOOTS, TacticalArmorItem.STYLE_ZIK));

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
