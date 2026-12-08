package com.warzone.drop.item;

import com.warzone.drop.WarzoneDropMod;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public enum ModArmorMaterials implements ArmorMaterial {
    GAS_MASK("gas_mask", 30, new int[]{2, 2, 2, 2}, 10, SoundEvents.ARMOR_EQUIP_LEATHER, 0.5F, 0.0F),
    // Точные показатели костюма Exo Heavy из survival_instinct-1.0.2-forge-1.20.1.jar:
    // Прочность x43 (473 / 688 / 645 / 559), Защита 4+8+10+5 = 27, Зачаров. 16, Твёрдость 4.0, Стойкость 0.10!
    NIKTO("nikto", 43, new int[]{4, 8, 10, 5}, 16, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.10F),
    GHOST("ghost", 43, new int[]{4, 8, 10, 5}, 16, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.10F),
    ZIK("zik",     43, new int[]{4, 8, 10, 5}, 16, SoundEvents.ARMOR_EQUIP_NETHERITE, 4.0F, 0.10F);

    private static final int[] BASE_DURABILITY = new int[]{13, 15, 16, 11};

    private final String name;
    private final int durabilityMultiplier;
    private final int[] defenseAmounts;
    private final int enchantability;
    private final SoundEvent equipSound;
    private final float toughness;
    private final float knockbackResistance;

    ModArmorMaterials(String name, int durabilityMultiplier, int[] defenseAmounts, int enchantability,
                      SoundEvent equipSound, float toughness, float knockbackResistance) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defenseAmounts = defenseAmounts;
        this.enchantability = enchantability;
        this.equipSound = equipSound;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
    }

    private int slotIndex(ArmorItem.Type type) {
        return switch (type) {
            case BOOTS -> 0;
            case LEGGINGS -> 1;
            case CHESTPLATE -> 2;
            case HELMET -> 3;
        };
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[slotIndex(type)] * durabilityMultiplier;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defenseAmounts[slotIndex(type)];
    }

    @Override
    public int getEnchantmentValue() { return enchantability; }

    @Override
    public SoundEvent getEquipSound() { return equipSound; }

    @Override
    public Ingredient getRepairIngredient() { return Ingredient.of(Items.IRON_INGOT); }

    @Override
    public String getName() { return WarzoneDropMod.MOD_ID + ":" + name; }

    @Override
    public float getToughness() { return toughness; }

    @Override
    public float getKnockbackResistance() { return knockbackResistance; }
}
