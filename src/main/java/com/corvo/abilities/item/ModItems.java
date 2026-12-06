package com.corvo.abilities.item;

import com.corvo.abilities.CorvoAbilitiesMod;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, CorvoAbilitiesMod.MOD_ID);

    public static final RegistryObject<Item> CORVO_MASK =
            ITEMS.register("corvo_mask", CorvoMaskItem::new);

    public static final RegistryObject<Item> CORVO_CHESTPLATE =
            ITEMS.register("corvo_chestplate", () -> new CorvoArmorItem(ArmorItem.Type.CHESTPLATE));

    public static final RegistryObject<Item> CORVO_LEGGINGS =
            ITEMS.register("corvo_leggings", () -> new CorvoArmorItem(ArmorItem.Type.LEGGINGS));

    public static final RegistryObject<Item> CORVO_BOOTS =
            ITEMS.register("corvo_boots", () -> new CorvoArmorItem(ArmorItem.Type.BOOTS));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
