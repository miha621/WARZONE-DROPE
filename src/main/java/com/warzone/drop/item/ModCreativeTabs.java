package com.warzone.drop.item;

import com.warzone.drop.WarzoneDropMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * Отдельная вкладка мода «Warzone» в инвентаре креатива:
 * все блоки управления, снаряжение и тактические предметы собраны в одном месте.
 */
public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WarzoneDropMod.MOD_ID);

    public static final RegistryObject<CreativeModeTab> WARZONE_TAB = CREATIVE_MODE_TABS.register("warzone_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.DROP_TABLET.get()))
                    .title(Component.translatable("creativetab.warzonedrop.warzone_tab"))
                    .displayItems((parameters, output) -> {
                        // Блоки управления матчем, зоной и магазином
                        output.accept(ModItems.DROP_CONSOLE_ITEM.get());
                        output.accept(ModItems.ZONE_GENERATOR_ITEM.get());
                        output.accept(ModItems.GULAG_CONSOLE_ITEM.get());
                        output.accept(ModItems.BUY_STATION_ITEM.get());
                        output.accept(ModItems.SUPPLY_BOX_ITEM.get());
                        output.accept(ModItems.SUPPLY_BOX_GOLD_ITEM.get());

                        // Тактический планшет и снаряжение
                        output.accept(ModItems.DROP_TABLET.get());
                        output.accept(ModItems.TEST_TABLET.get());
                        output.accept(GasMaskItem.createFreshMask());
                        output.accept(ModItems.GAS_FILTER.get());
                        output.accept(ModItems.ARMOR_PLATE.get());
                        output.accept(ModItems.SELF_REVIVE.get());
                        output.accept(ModItems.UAV_TABLET.get());
                        output.accept(ModItems.LOADOUT_MARKER.get());
                        output.accept(ModItems.WARZONE_CASH.get());

                        // Объёмные 3D-комплекты брони оперативников: «Никто» и «Гоуст»
                        output.accept(ModItems.NIKTO_HELMET.get());
                        output.accept(ModItems.NIKTO_CHESTPLATE.get());
                        output.accept(ModItems.NIKTO_LEGGINGS.get());
                        output.accept(ModItems.NIKTO_BOOTS.get());

                        output.accept(ModItems.GHOST_HELMET.get());
                        output.accept(ModItems.GHOST_CHESTPLATE.get());
                        output.accept(ModItems.GHOST_LEGGINGS.get());
                        output.accept(ModItems.GHOST_BOOTS.get());

                        // Комплект 3D-брони «Зик» (Солдат-защитник)
                        output.accept(ModItems.ZIK_HELMET.get());
                        output.accept(ModItems.ZIK_CHESTPLATE.get());
                        output.accept(ModItems.ZIK_LEGGINGS.get());
                        output.accept(ModItems.ZIK_BOOTS.get());
                    })
                    .build());

    public static void register(IEventBus bus) {
        CREATIVE_MODE_TABS.register(bus);
    }
}
