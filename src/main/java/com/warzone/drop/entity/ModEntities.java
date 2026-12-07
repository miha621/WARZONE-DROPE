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
                            .clientTrackingRange(36)
                            .updateInterval(1)
                            .build("drop_plane"));

    public static final RegistryObject<EntityType<GasMissileEntity>> GAS_MISSILE =
            ENTITY_TYPES.register("gas_missile", () ->
                    EntityType.Builder.<GasMissileEntity>of(GasMissileEntity::new, MobCategory.MISC)
                            .sized(2.2F, 6.0F)
                            .clientTrackingRange(36)
                            .updateInterval(1)
                            .build("gas_missile"));

    public static final RegistryObject<EntityType<ExtractionHeliEntity>> EXTRACTION_HELI =
            ENTITY_TYPES.register("extraction_heli", () ->
                    EntityType.Builder.<ExtractionHeliEntity>of(ExtractionHeliEntity::new, MobCategory.MISC)
                            .sized(4.5F, 3.2F)
                            .clientTrackingRange(36)
                            .updateInterval(1)
                            .build("extraction_heli"));

    public static final RegistryObject<EntityType<LoadoutCrateEntity>> LOADOUT_CRATE =
            ENTITY_TYPES.register("loadout_crate", () ->
                    EntityType.Builder.<LoadoutCrateEntity>of(LoadoutCrateEntity::new, MobCategory.MISC)
                            .sized(1.4F, 1.3F)
                            .clientTrackingRange(24)
                            .updateInterval(2)
                            .build("loadout_crate"));

    public static final RegistryObject<EntityType<GulagBossEntity>> GULAG_BOSS =
            ENTITY_TYPES.register("gulag_boss", () ->
                    EntityType.Builder.<GulagBossEntity>of(GulagBossEntity::new, MobCategory.MONSTER)
                            .sized(0.78F, 2.08F)
                            .clientTrackingRange(12)
                            .updateInterval(2)
                            .build("gulag_boss"));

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
