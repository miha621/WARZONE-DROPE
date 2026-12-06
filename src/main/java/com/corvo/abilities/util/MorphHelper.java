package com.corvo.abilities.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class MorphHelper {

    private static final Set<String> FLYING_ANIMALS = Set.of(
            "minecraft:bat",
            "minecraft:parrot",
            "minecraft:bee",
            "minecraft:allay"
    );

    private static final Set<String> AQUATIC_ANIMALS = Set.of(
            "minecraft:cod",
            "minecraft:salmon",
            "minecraft:tropical_fish",
            "minecraft:pufferfish",
            "minecraft:squid",
            "minecraft:glow_squid",
            "minecraft:dolphin",
            "minecraft:axolotl",
            "minecraft:turtle",
            "minecraft:tadpole",
            "minecraft:frog"
    );

    private static final Set<String> FAST_RUNNERS = Set.of(
            "minecraft:horse",
            "minecraft:donkey",
            "minecraft:mule",
            "minecraft:skeleton_horse",
            "minecraft:zombie_horse",
            "minecraft:camel",
            "minecraft:fox",
            "minecraft:ocelot",
            "minecraft:cat",
            "minecraft:wolf"
    );

    private static final Set<String> HIGH_JUMPERS = Set.of(
            "minecraft:rabbit",
            "minecraft:goat",
            "minecraft:frog",
            "minecraft:cat",
            "minecraft:ocelot",
            "minecraft:fox",
            "minecraft:horse"
    );

    private static final Set<String> GLIDERS = Set.of(
            "minecraft:chicken"
    );

    public static boolean canFly(String morphId) {
        return morphId != null && FLYING_ANIMALS.contains(morphId);
    }

    public static boolean isAquatic(String morphId) {
        return morphId != null && AQUATIC_ANIMALS.contains(morphId);
    }

    public static boolean isFastRunner(String morphId) {
        return morphId != null && FAST_RUNNERS.contains(morphId);
    }

    public static boolean isHighJumper(String morphId) {
        return morphId != null && HIGH_JUMPERS.contains(morphId);
    }

    public static boolean canGlide(String morphId) {
        return morphId != null && GLIDERS.contains(morphId);
    }

    public static String getAbilityDescription(EntityType<?> type) {
        if (type == null) return "";
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        if (key == null) return "";
        String id = key.toString();

        List<String> perks = new ArrayList<>();
        if (canFly(id)) perks.add("Полёт");
        if (isAquatic(id)) perks.add("Дыхание и быстрое плавание");
        if (isFastRunner(id)) perks.add("Быстрый бег");
        if (isHighJumper(id)) perks.add("Высокий прыжок");
        if (canGlide(id)) perks.add("Планирование");

        if (perks.isEmpty()) {
            return "Маскировка и размер животного";
        }
        return String.join(" + ", perks);
    }

    public static boolean isPeacefulAnimal(EntityType<?> type) {
        if (type == null || type == EntityType.PLAYER) return false;
        MobCategory cat = type.getCategory();
        return cat == MobCategory.CREATURE
                || cat == MobCategory.AMBIENT
                || cat == MobCategory.WATER_CREATURE
                || cat == MobCategory.WATER_AMBIENT
                || cat == MobCategory.AXOLOTLS
                || cat == MobCategory.UNDERGROUND_WATER_CREATURE;
    }

    public static List<EntityType<?>> getAllPeacefulAnimals(Level level) {
        List<EntityType<?>> list = new ArrayList<>();
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            if (!isPeacefulAnimal(type)) continue;
            try {
                Entity test = type.create(level);
                if (test instanceof LivingEntity) {
                    list.add(type);
                }
            } catch (Exception ignored) {
            }
        }
        list.sort(Comparator.comparing(t -> t.getDescription().getString(), String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public static boolean isValidMorphId(String id) {
        if (id == null || id.isEmpty()) return true;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return false;
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
        return isPeacefulAnimal(type);
    }
}
