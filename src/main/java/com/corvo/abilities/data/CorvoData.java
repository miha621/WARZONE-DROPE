package com.corvo.abilities.data;

import com.corvo.abilities.CorvoAbilitiesMod;
import com.corvo.abilities.item.ModItems;
import com.corvo.abilities.network.BlinkC2SPacket;
import com.corvo.abilities.network.ModMessages;
import com.corvo.abilities.network.SyncBlinkShadowS2CPacket;
import com.corvo.abilities.network.SyncInvisibilityS2CPacket;
import com.corvo.abilities.network.SyncMarkS2CPacket;
import com.corvo.abilities.network.SyncMorphS2CPacket;
import com.corvo.abilities.util.MorphHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = CorvoAbilitiesMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class CorvoData {
    public static final String MARK_KEY = "corvo_has_outsider_mark";
    public static final String INVIS_KEY = "corvo_invisibility_active";
    public static final String MORPH_KEY = "corvo_morph_entity";
    private static final String MORPH_FLIGHT_KEY = "corvo_morph_granted_flight";

    private static final String BLINK_FALL_IMMUNE_KEY = "corvo_blink_fall_immune";
    private static final String BLINK_FALL_GRACE_KEY = "corvo_blink_fall_grace";

    private static final String DJUMP_FALL_IMMUNE_KEY = "corvo_djump_fall_immune";
    private static final String DJUMP_FALL_AGE_KEY = "corvo_djump_fall_age";
    private static final String DJUMP_FALL_GRACE_KEY = "corvo_djump_fall_grace";

    // До 3.75 секунды (75 тиков) комфортного зависания в воздухе при прицеливании Переносом
    public static final int MAX_AIM_HOVER_TICKS = 75;

    public static class ServerBlinkDash {
        public final Vec3 startPos;
        public final Vec3 targetPos;
        public final int totalTicks;
        public int currentTick = 0;

        public ServerBlinkDash(Vec3 startPos, Vec3 targetPos, int totalTicks) {
            this.startPos = startPos;
            this.targetPos = targetPos;
            this.totalTicks = totalTicks;
        }
    }

    private static class AimHoverState {
        boolean aiming = false;
        int hoverTicks = 0;
        boolean appliedNoGravity = false;
    }

    private static final Map<UUID, ServerBlinkDash> ACTIVE_DASHES = new HashMap<>();
    private static final Map<UUID, AimHoverState> AIM_HOVER_STATES = new HashMap<>();

    public static void setBlinkAiming(ServerPlayer player, boolean aiming) {
        AimHoverState state = AIM_HOVER_STATES.computeIfAbsent(player.getUUID(), k -> new AimHoverState());
        state.aiming = aiming;
        if (!aiming && state.appliedNoGravity && !ACTIVE_DASHES.containsKey(player.getUUID())) {
            player.setNoGravity(false);
            state.appliedNoGravity = false;
        }
    }

    public static void startServerBlinkDash(ServerPlayer player, Vec3 startPos, Vec3 targetPos, int ticks) {
        ACTIVE_DASHES.put(player.getUUID(), new ServerBlinkDash(startPos, targetPos, ticks));
        AimHoverState hover = AIM_HOVER_STATES.computeIfAbsent(player.getUUID(), k -> new AimHoverState());
        hover.aiming = false;
        hover.hoverTicks = 0; // Обновляем запас зависания после каждого телепорта
        hover.appliedNoGravity = false;

        player.noPhysics = true;
        player.setNoGravity(true);
        player.fallDistance = 0.0F;
        player.getPersistentData().putBoolean(BLINK_FALL_IMMUNE_KEY, true);
        player.getPersistentData().putInt(BLINK_FALL_GRACE_KEY, 0);
    }

    public static void grantDoubleJumpFallImmunity(ServerPlayer player) {
        player.fallDistance = 0.0F;
        player.getPersistentData().putBoolean(DJUMP_FALL_IMMUNE_KEY, true);
        player.getPersistentData().putInt(DJUMP_FALL_AGE_KEY, 0);
        player.getPersistentData().putInt(DJUMP_FALL_GRACE_KEY, 0);
    }

    public static boolean isBlinkFallImmune(Player player) {
        return ACTIVE_DASHES.containsKey(player.getUUID())
                || player.getPersistentData().getBoolean(BLINK_FALL_IMMUNE_KEY);
    }

    public static boolean isDoubleJumpFallImmune(Player player) {
        return player.getPersistentData().getBoolean(DJUMP_FALL_IMMUNE_KEY);
    }

    public static boolean isFallImmune(Player player) {
        return isBlinkFallImmune(player) || isDoubleJumpFallImmune(player);
    }

    public static boolean isWearingFullCorvoSet(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CORVO_MASK.get())
                && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.CORVO_CHESTPLATE.get())
                && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CORVO_LEGGINGS.get())
                && player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CORVO_BOOTS.get());
    }

    public static boolean hasMark(Player player) {
        return player.getPersistentData().getBoolean(MARK_KEY);
    }

    public static boolean isInvisible(Player player) {
        return player.getPersistentData().getBoolean(INVIS_KEY);
    }

    public static String getMorphId(Player player) {
        return player.getPersistentData().getString(MORPH_KEY);
    }

    public static void grantMark(ServerPlayer player, boolean playRevealAnim) {
        player.getPersistentData().putBoolean(MARK_KEY, true);
        ModMessages.sendToTrackingAndSelf(new SyncMarkS2CPacket(player.getId(), true, playRevealAnim), player);
    }

    public static void setInvisible(ServerPlayer player, boolean invisible) {
        player.getPersistentData().putBoolean(INVIS_KEY, invisible);
        ModMessages.sendToTrackingAndSelf(new SyncInvisibilityS2CPacket(player.getId(), invisible), player);
    }

    public static void setMorph(ServerPlayer player, String entityId) {
        String safeId = entityId == null ? "" : entityId;
        player.getPersistentData().putString(MORPH_KEY, safeId);
        updateMorphFlight(player, safeId);
        player.refreshDimensions();
        ModMessages.sendToTrackingAndSelf(new SyncMorphS2CPacket(player.getId(), safeId), player);
    }

    private static void updateMorphFlight(ServerPlayer player, String morphId) {
        boolean shouldFly = MorphHelper.canFly(morphId);
        boolean grantedBefore = player.getPersistentData().getBoolean(MORPH_FLIGHT_KEY);

        if (shouldFly) {
            if (!player.isCreative() && !player.isSpectator()) {
                if (!player.getAbilities().mayfly) {
                    player.getAbilities().mayfly = true;
                    player.onUpdateAbilities();
                }
                player.getPersistentData().putBoolean(MORPH_FLIGHT_KEY, true);
            }
        } else if (grantedBefore) {
            player.getPersistentData().putBoolean(MORPH_FLIGHT_KEY, false);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    public static void syncAllForSelf(ServerPlayer player) {
        ModMessages.sendToTrackingAndSelf(new SyncMarkS2CPacket(player.getId(), hasMark(player), false), player);
        ModMessages.sendToTrackingAndSelf(new SyncInvisibilityS2CPacket(player.getId(), isInvisible(player)), player);
        ModMessages.sendToTrackingAndSelf(new SyncMorphS2CPacket(player.getId(), getMorphId(player)), player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;

        // 1. Плавный серверный невидимый рывок Переноса (Blink)
        ServerBlinkDash dash = ACTIVE_DASHES.get(player.getUUID());
        if (dash != null) {
            dash.currentTick++;
            player.fallDistance = 0.0F;
            player.setDeltaMovement(Vec3.ZERO);
            player.setNoGravity(true);
            ServerLevel level = player.serverLevel();

            if (dash.currentTick <= dash.totalTicks) {
                float linearT = (float) dash.currentTick / (float) dash.totalTicks;
                float easedT = 1.0F - (1.0F - linearT) * (1.0F - linearT);
                Vec3 nextPos = dash.startPos.lerp(dash.targetPos, easedT);
                player.setPos(nextPos.x, nextPos.y, nextPos.z);
                player.noPhysics = true;

                // Небольшой след дыма + немного синих частичек
                level.sendParticles(ParticleTypes.SMOKE, nextPos.x, nextPos.y + 0.85, nextPos.z, 2, 0.12, 0.24, 0.12, 0.008);
                level.sendParticles(BlinkC2SPacket.BLUE_BLINK_PARTICLE, nextPos.x, nextPos.y + 0.85, nextPos.z, 2, 0.14, 0.26, 0.14, 0.01);
            } else {
                ACTIVE_DASHES.remove(player.getUUID());
                player.noPhysics = player.isSpectator();
                player.setNoGravity(false);
                player.fallDistance = 0.0F;
                if (player.position().distanceToSqr(dash.targetPos) > 0.25D) {
                    player.teleportTo(dash.targetPos.x, dash.targetPos.y, dash.targetPos.z);
                }
                ModMessages.sendToTrackingAndSelf(new SyncBlinkShadowS2CPacket(player.getId(), 0), player);
            }
        } else {
            // 1.5. Зависание в воздухе при прицеливании Переносом (удержание R в прыжке/полёте)
            AimHoverState hover = AIM_HOVER_STATES.get(player.getUUID());
            if (hover != null) {
                boolean grounded = player.onGround() || player.isInWater() || player.onClimbable();
                if (grounded) {
                    hover.hoverTicks = 0;
                    if (hover.appliedNoGravity) {
                        player.setNoGravity(false);
                        hover.appliedNoGravity = false;
                    }
                } else if (hover.aiming
                        && !player.getAbilities().flying
                        && !player.isPassenger()
                        && !player.isFallFlying()
                        && hover.hoverTicks < MAX_AIM_HOVER_TICKS) {
                    hover.hoverTicks++;
                    hover.appliedNoGravity = true;
                    player.setNoGravity(true);
                    player.setDeltaMovement(Vec3.ZERO);
                    player.fallDistance = 0.0F;
                } else if (hover.appliedNoGravity) {
                    player.setNoGravity(false);
                    hover.appliedNoGravity = false;
                }
            }
        }

        // 2. Полная защита от урона падением после Переноса до безопасного приземления
        if (player.getPersistentData().getBoolean(BLINK_FALL_IMMUNE_KEY)) {
            player.fallDistance = 0.0F;
            if (!ACTIVE_DASHES.containsKey(player.getUUID())) {
                if (player.onGround() || player.isInWater() || player.onClimbable()) {
                    int grace = player.getPersistentData().getInt(BLINK_FALL_GRACE_KEY) + 1;
                    if (grace >= 6) {
                        player.getPersistentData().putBoolean(BLINK_FALL_IMMUNE_KEY, false);
                        player.getPersistentData().putInt(BLINK_FALL_GRACE_KEY, 0);
                    } else {
                        player.getPersistentData().putInt(BLINK_FALL_GRACE_KEY, grace);
                    }
                } else {
                    player.getPersistentData().putInt(BLINK_FALL_GRACE_KEY, 0);
                }
            }
        }

        // 3. Полная защита от урона падением после Двойного прыжка до приземления
        if (player.getPersistentData().getBoolean(DJUMP_FALL_IMMUNE_KEY)) {
            player.fallDistance = 0.0F;
            int age = player.getPersistentData().getInt(DJUMP_FALL_AGE_KEY) + 1;
            player.getPersistentData().putInt(DJUMP_FALL_AGE_KEY, age);

            if (age >= 4 && (player.onGround() || player.isInWater() || player.onClimbable())) {
                int grace = player.getPersistentData().getInt(DJUMP_FALL_GRACE_KEY) + 1;
                if (grace >= 5) {
                    player.getPersistentData().putBoolean(DJUMP_FALL_IMMUNE_KEY, false);
                    player.getPersistentData().putInt(DJUMP_FALL_AGE_KEY, 0);
                    player.getPersistentData().putInt(DJUMP_FALL_GRACE_KEY, 0);
                } else {
                    player.getPersistentData().putInt(DJUMP_FALL_GRACE_KEY, grace);
                }
            } else {
                player.getPersistentData().putInt(DJUMP_FALL_GRACE_KEY, 0);
            }
        }

        // 4. Пассивный бонус полного комплекта брони Корво Аттано
        if (isWearingFullCorvoSet(player) && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, false, false, false));
        }

        // 5. Способности животных в облике превращения
        String morphId = getMorphId(player);
        if (morphId != null && !morphId.isEmpty()) {
            if (MorphHelper.canFly(morphId)) {
                updateMorphFlight(player, morphId);
                player.fallDistance = 0.0F;
            }

            if (MorphHelper.isAquatic(morphId)) {
                player.setAirSupply(player.getMaxAirSupply());
                if (player.tickCount % 15 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, false, false, false));
                }
                if (player.isInWater() && player.tickCount % 10 == 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 35, 0, false, false, false));
                }
            }

            if (MorphHelper.isFastRunner(morphId) && player.tickCount % 15 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 45, 1, false, false, false));
            }

            if (MorphHelper.isHighJumper(morphId) && player.tickCount % 15 == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.JUMP, 45, 1, false, false, false));
            }

            if (MorphHelper.canGlide(morphId)) {
                if (!player.onGround() && player.getDeltaMovement().y < -0.05) {
                    player.fallDistance = 0.0F;
                    if (player.tickCount % 8 == 0) {
                        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 25, 0, false, false, false));
                    }
                }
            }
        } else if (player.getPersistentData().getBoolean(MORPH_FLIGHT_KEY)) {
            updateMorphFlight(player, "");
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && isFallImmune(player)) {
            event.setDistance(0.0F);
            event.setDamageMultiplier(0.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getSource().is(DamageTypes.FALL)
                && isFallImmune(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        boolean hadMark = event.getOriginal().getPersistentData().getBoolean(MARK_KEY);
        event.getEntity().getPersistentData().putBoolean(MARK_KEY, hadMark);
        event.getEntity().getPersistentData().putBoolean(INVIS_KEY, false);
        event.getEntity().getPersistentData().putString(MORPH_KEY, "");
        event.getEntity().getPersistentData().putBoolean(MORPH_FLIGHT_KEY, false);
        event.getEntity().getPersistentData().putBoolean(BLINK_FALL_IMMUNE_KEY, false);
        event.getEntity().getPersistentData().putInt(BLINK_FALL_GRACE_KEY, 0);
        event.getEntity().getPersistentData().putBoolean(DJUMP_FALL_IMMUNE_KEY, false);
        event.getEntity().getPersistentData().putInt(DJUMP_FALL_AGE_KEY, 0);
        event.getEntity().getPersistentData().putInt(DJUMP_FALL_GRACE_KEY, 0);
        ACTIVE_DASHES.remove(event.getEntity().getUUID());
        AIM_HOVER_STATES.remove(event.getEntity().getUUID());
        event.getEntity().setNoGravity(false);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE_DASHES.remove(event.getEntity().getUUID());
        AIM_HOVER_STATES.remove(event.getEntity().getUUID());
        event.getEntity().setNoGravity(false);
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            updateMorphFlight(sp, getMorphId(sp));
            syncAllForSelf(sp);
            sp.refreshDimensions();
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            sp.setNoGravity(false);
            syncAllForSelf(sp);
            sp.refreshDimensions();
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ACTIVE_DASHES.remove(sp.getUUID());
            AIM_HOVER_STATES.remove(sp.getUUID());
            sp.setNoGravity(false);
            sp.getPersistentData().putBoolean(BLINK_FALL_IMMUNE_KEY, false);
            sp.getPersistentData().putBoolean(DJUMP_FALL_IMMUNE_KEY, false);
            updateMorphFlight(sp, getMorphId(sp));
            syncAllForSelf(sp);
            sp.refreshDimensions();
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer tracked && event.getEntity() instanceof ServerPlayer viewer) {
            ModMessages.sendToPlayer(new SyncMarkS2CPacket(tracked.getId(), hasMark(tracked), false), viewer);
            ModMessages.sendToPlayer(new SyncInvisibilityS2CPacket(tracked.getId(), isInvisible(tracked)), viewer);
            ModMessages.sendToPlayer(new SyncMorphS2CPacket(tracked.getId(), getMorphId(tracked)), viewer);
        }
    }

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) return;

        String morphId = getMorphId(player);
        if (morphId == null || morphId.isEmpty()) return;

        ResourceLocation rl = ResourceLocation.tryParse(morphId);
        if (rl == null) return;

        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(rl);
        if (type == null) return;

        EntityDimensions dims = type.getDimensions();
        if (dims != null && dims.width > 0.05F && dims.height > 0.05F) {
            event.setNewSize(dims);
            event.setNewEyeHeight(Math.max(0.2F, dims.height * 0.85F));
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof Player player && isInvisible(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlaySoundAtEntity(PlayLevelSoundEvent.AtEntity event) {
        if (event.getEntity() instanceof Player player && isInvisible(player)) {
            if (isFootstepOrMovementSound(event.getSound().unwrapKey().map(ResourceKey::location).orElse(null))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlaySoundAtPosition(PlayLevelSoundEvent.AtPosition event) {
        ResourceLocation soundLoc = event.getSound().unwrapKey().map(ResourceKey::location).orElse(null);
        if (!isFootstepOrMovementSound(soundLoc)) return;

        Level level = event.getLevel();
        if (level == null) return;

        Vec3 soundPos = event.getPosition();
        for (Player player : level.players()) {
            if (isInvisible(player) && player.position().distanceToSqr(soundPos) < 5.0D) {
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onVanillaGameEvent(VanillaGameEvent event) {
        if (event.getCause() instanceof Player player && isInvisible(player)) {
            GameEvent ge = event.getVanillaEvent();
            if (ge == GameEvent.STEP || ge == GameEvent.HIT_GROUND || ge == GameEvent.SWIM || ge == GameEvent.SPLASH) {
                event.setCanceled(true);
            }
        }
    }

    private static boolean isFootstepOrMovementSound(ResourceLocation loc) {
        if (loc == null) return false;
        String path = loc.getPath();
        return path.endsWith(".step")
                || path.contains("step.")
                || path.endsWith(".swim")
                || path.contains("small_fall")
                || path.contains("big_fall")
                || path.endsWith(".splash");
    }
}
