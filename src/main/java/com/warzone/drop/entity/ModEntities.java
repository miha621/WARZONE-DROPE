package com.warzone.drop.entity;

import com.warzone.drop.WarzoneDropMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, WarzoneDropMod.MOD_ID);

    public static final RegistryObject<EntityType<DropPlaneEntity>> DROP_PLANE =
            ENTITY_TYPES.register("drop_plane", () ->
                    EntityType.Builder.<DropPlaneEntity>of(DropPlaneEntity::new, MobCategory.MISC)
                            .sized(5.5F, 3.8F)
                            .clientTrackingRange(32)
                            .updateInterval(1)
                            .build("drop_plane"));

    public static final RegistryObject<EntityType<CutsceneCameraEntity>> CUTSCENE_CAMERA =
            ENTITY_TYPES.register("cutscene_camera", () ->
                    EntityType.Builder.<CutsceneCameraEntity>of(CutsceneCameraEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .noSummon()
                            .clientTrackingRange(4)
                            .build("cutscene_camera"));

    public static void register(IEventBus bus) {
        ENTITY_TYPES.register(bus);
    }
}
