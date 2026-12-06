package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.GasMaskItem;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncPlayerDropStateS2CPacket;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class DropManager {
    public static final int STATE_NONE = 0;
    public static final int STATE_SKYDIVING = 1;
    public static final int STATE_PARACHUTE = 2;

    public static final int TARGET_ALL = 0;
    public static final int TARGET_NEARBY = 1;
    public static final int TARGET_SELF = 2;

    private static DropPlaneEntity activePlane = null;
    private static final Map<UUID, Integer> PLAYER_STATES = new HashMap<>();
    private static final Map<UUID, Boolean> PLAYER_AUTO_CHUTE = new HashMap<>();
    private static final Set<UUID> ALLOW_DISMOUNT = new HashSet<>();
    private static final Set<UUID> LANDING_GRACE = new HashSet<>();

    public static int getPlayerState(UUID uuid) {
        return PLAYER_STATES.getOrDefault(uuid, STATE_NONE);
    }

    public static void clearPlaneIfMatches(DropPlaneEntity plane) {
        if (activePlane == plane) activePlane = null;
    }

    public static void startDropSequence(ServerPlayer initiator,
                                         double startX, double startZ,
                                         double endX, double endZ,
                                         double altitudeY, float speed,
                                         int targetMode, boolean autoParachute,
                                         boolean fullIntroSequence, int boardingSeconds) {
        ServerLevel level = initiator.serverLevel();
        stopActiveDrop(level);

        List<ServerPlayer> participants = new ArrayList<>();
        if (targetMode == TARGET_SELF) {
            participants.add(initiator);
        } else if (targetMode == TARGET_NEARBY) {
            for (ServerPlayer p : level.players()) {
                if (p.distanceToSqr(initiator) <= 100.0 * 100.0) participants.add(p);
            }
        } else {
            participants.addAll(level.players());
        }
        if (participants.isEmpty()) participants.add(initiator);

        DropPlaneEntity plane = ModEntities.DROP_PLANE.get().create(level);
        if (plane == null) return;

        Vec3 start = new Vec3(startX, altitudeY, startZ);
        Vec3 end = new Vec3(endX, altitudeY, endZ);
        if (start.distanceToSqr(end) < 100.0) end = start.add(0, 0, 400.0);

        // Позиционируем самолёт на взлётной площадке перед игроком (в 14 блоках впереди) для фазы погрузки!
        Vec3 lookFlat = new Vec3(initiator.getLookAngle().x, 0.0, initiator.getLookAngle().z);
        if (lookFlat.lengthSqr() < 0.01) lookFlat = new Vec3(0, 0, 1);
        else lookFlat = lookFlat.normalize();

        double rwX = initiator.getX() + lookFlat.x * 13.0;
        double rwZ = initiator.getZ() + lookFlat.z * 13.0;
        int rwY = Math.max((int) initiator.getY(), level.getHeight(Heightmap.Types.WORLD_SURFACE, (int) rwX, (int) rwZ));
        float rwYaw = (float) Math.toDegrees(Math.atan2(-lookFlat.x, lookFlat.z));

        // Сохраняем центр маршрута как центр газовой зоны, если центр зоны ещё не настраивался
        if (!GasZoneManager.hasCustomCenter) {
            GasZoneManager.cfgCenterX = (startX + endX) * 0.5;
            GasZoneManager.cfgCenterZ = (startZ + endZ) * 0.5;
        }

        plane.configureFlight(start, end, speed, autoParachute, fullIntroSequence, boardingSeconds,
                new Vec3(rwX, rwY + 0.35, rwZ), rwYaw, participants);
        level.addFreshEntity(plane);
        activePlane = plane;
        TeamManager.startMatch(level, participants);

        if (!fullIntroSequence) {
            for (ServerPlayer sp : participants) {
                setPlayerDropState(sp, STATE_NONE);
                PLAYER_AUTO_CHUTE.put(sp.getUUID(), autoParachute);
                LANDING_GRACE.add(sp.getUUID());
                sp.fallDistance = 0.0F;
                sp.teleportTo(plane.getX(), plane.getY() + 0.5, plane.getZ());
                sp.startRiding(plane, true);
                sp.displayClientMessage(Component.literal("§a[WARZONE] §fПодготовка к высадке! Борт C-130 входит в зону."), true);
            }
        } else {
            for (ServerPlayer sp : participants) {
                setPlayerDropState(sp, STATE_NONE);
                PLAYER_AUTO_CHUTE.put(sp.getUUID(), autoParachute);
                LANDING_GRACE.add(sp.getUUID());
                sp.displayClientMessage(Component.literal("§a[ПОГРУЗКА] §fБорт C-130 на полосе! Заходите на рампу — взлёт через " + boardingSeconds + "с!"), true);
            }
        }
    }

    public static void stopActiveDrop(ServerLevel level) {
        if (activePlane != null && activePlane.isAlive()) {
            List<ServerPlayer> riders = new ArrayList<>();
            for (var e : activePlane.getPassengers()) {
                if (e instanceof ServerPlayer sp) riders.add(sp);
            }
            for (ServerPlayer sp : riders) {
                ejectPlayerFromPlane(sp, activePlane);
            }
            activePlane.discard();
        }
        activePlane = null;
        TeamManager.endMatch(level);
    }

    public static void ejectPlayerFromPlane(ServerPlayer player, DropPlaneEntity plane) {
        UUID uuid = player.getUUID();
        ALLOW_DISMOUNT.add(uuid);
        player.stopRiding();
        ALLOW_DISMOUNT.remove(uuid);

        Vec3 exitPos = plane.localToWorld(0.0, -0.35, -7.8);
        Vec3 backDir = plane.getFlightDirection().scale(-0.45);
        player.teleportTo(exitPos.x, exitPos.y, exitPos.z);
        player.setDeltaMovement(backDir.x, -0.35, backDir.z);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        LANDING_GRACE.add(uuid);
        PLAYER_AUTO_CHUTE.put(uuid, plane.isAutoParachute());
        setPlayerDropState(player, STATE_SKYDIVING);

        // ВЫДАЁМ ПРОТИВОГАЗ (С ФИЛЬТРОМ НА 2 МИНУТЫ) В ИНВЕНТАРЬ ПОСЛЕ ПРЫЖКА С САМОЛЁТА!
        boolean alreadyHasMask = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.GAS_MASK.get())) {
                alreadyHasMask = true;
                break;
            }
        }
        if (!alreadyHasMask) {
            ItemStack mask = GasMaskItem.createFreshMask();
            if (!player.getInventory().add(mask)) {
                player.drop(mask, false);
            }
        }

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.CLOUD, exitPos.x, exitPos.y, exitPos.z, 12, 0.4, 0.4, 0.4, 0.05);
        sl.playSound(null, exitPos.x, exitPos.y, exitPos.z,
                ModSounds.JUMP_WHOOSH.get(), SoundSource.PLAYERS, 1.0F, 0.85F);
        player.displayClientMessage(Component.literal("§e[ПРЫЖОК!] §aПротивогаз (2:00) выдан! §f[ПРОБЕЛ] — парашют"), true);
    }

    /**
     * Возрождение выбывшего напарника в воздухе с автоматически раскрытым 3D-парашютом
     * (при покупке возрождения на Станции покупок).
     */
    public static void deployAirRespawnWithParachute(ServerPlayer player) {
        UUID uuid = player.getUUID();
        player.fallDistance = 0.0F;
        LANDING_GRACE.add(uuid);
        PLAYER_AUTO_CHUTE.put(uuid, true);
        setPlayerDropState(player, STATE_PARACHUTE);

        // Гарантируем наличие противогаза в инвентаре
        boolean hasMask = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(ModItems.GAS_MASK.get())) {
                hasMask = true;
                break;
            }
        }
        if (!hasMask) {
            ItemStack mask = GasMaskItem.createFreshMask();
            if (!player.getInventory().add(mask)) player.drop(mask, false);
        }

        ServerLevel sl = player.serverLevel();
        sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 2.0, player.getZ(), 10, 0.6, 0.2, 0.6, 0.03);
        sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.CHUTE_OPEN.get(), SoundSource.PLAYERS, 1.0F, 0.95F);
        player.displayClientMessage(Component.literal("§a[ВОЗРОЖДЕНИЕ В ВОЗДУХЕ] §fПарашют раскрыт — выбирайте точку приземления (WASD)!"), true);
    }

    public static void setParachuteState(ServerPlayer player, boolean deploy) {
        UUID uuid = player.getUUID();
        int cur = getPlayerState(uuid);
        if (cur == STATE_NONE) return;

        if (deploy && cur == STATE_SKYDIVING) {
            setPlayerDropState(player, STATE_PARACHUTE);
            player.fallDistance = 0.0F;
            ServerLevel sl = player.serverLevel();
            sl.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 2.0, player.getZ(), 10, 0.6, 0.2, 0.6, 0.03);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.CHUTE_OPEN.get(), SoundSource.PLAYERS, 1.0F, 0.9F);
            player.displayClientMessage(Component.literal("§a[ПАРАШЮТ РАСКРЫТ] §7[Shift] — отцепить и пикировать"), true);
        } else if (!deploy && cur == STATE_PARACHUTE) {
            setPlayerDropState(player, STATE_SKYDIVING);
            player.displayClientMessage(Component.literal("§e[ПИКИРОВАНИЕ] §7[Пробел] — снова открыть парашют"), true);
        }
    }

    public static void setPlayerDropState(ServerPlayer player, int state) {
        if (state == STATE_NONE) PLAYER_STATES.remove(player.getUUID());
        else PLAYER_STATES.put(player.getUUID(), state);
        ModMessages.sendToTrackingAndSelf(new SyncPlayerDropStateS2CPacket(player.getId(), state), player);
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.isDismounting()
                && event.getEntityBeingMounted() instanceof DropPlaneEntity plane
                && event.getEntityMounting() instanceof ServerPlayer sp) {
            if (ALLOW_DISMOUNT.contains(sp.getUUID())) return;

            if (plane.getPhase() < DropPlaneEntity.PHASE_DROP_OPEN) {
                event.setCanceled(true);
            } else if (plane.getPhase() == DropPlaneEntity.PHASE_DROP_OPEN) {
                event.setCanceled(true);
                ejectPlayerFromPlane(sp, plane);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer sp)) return;

        UUID uuid = sp.getUUID();
        int state = getPlayerState(uuid);

        if (sp.getVehicle() instanceof DropPlaneEntity) {
            sp.fallDistance = 0.0F;
            return;
        }

        if (state == STATE_SKYDIVING || state == STATE_PARACHUTE) {
            sp.fallDistance = 0.0F;
            if (state == STATE_SKYDIVING && PLAYER_AUTO_CHUTE.getOrDefault(uuid, true)) {
                if (isGroundWithin(sp, 18)) {
                    setParachuteState(sp, true);
                    state = STATE_PARACHUTE;
                }
            }
            if (sp.onGround() || sp.isInWater() || sp.onClimbable()) {
                setPlayerDropState(sp, STATE_NONE);
                sp.displayClientMessage(Component.literal("§a[ВЫСАДКА ЗАВЕРШЕНА] §fУдачи в бою!"), true);
            }
        } else if (LANDING_GRACE.contains(uuid)) {
            sp.fallDistance = 0.0F;
            if (sp.onGround() || sp.isInWater()) {
                LANDING_GRACE.remove(uuid);
            }
        }
    }

    private static boolean isGroundWithin(ServerPlayer player, int maxDist) {
        BlockPos.MutableBlockPos pos = player.blockPosition().mutable();
        for (int i = 1; i <= maxDist; i++) {
            pos.setY(player.blockPosition().getY() - i);
            if (pos.getY() < player.level().getMinBuildHeight()) return false;
            if (!player.level().getBlockState(pos).isAir()) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player p) {
            UUID uuid = p.getUUID();
            if (getPlayerState(uuid) != STATE_NONE || LANDING_GRACE.contains(uuid) || p.getVehicle() instanceof DropPlaneEntity) {
                event.setDistance(0.0F);
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof Player p) {
            if (p.getVehicle() instanceof DropPlaneEntity) {
                event.setCanceled(true);
                return;
            }
            if (event.getSource().is(DamageTypes.FALL)
                    && (getPlayerState(p.getUUID()) != STATE_NONE || LANDING_GRACE.contains(p.getUUID()))) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID uuid = event.getEntity().getUUID();
        PLAYER_STATES.remove(uuid);
        PLAYER_AUTO_CHUTE.remove(uuid);
        LANDING_GRACE.remove(uuid);
        ALLOW_DISMOUNT.remove(uuid);
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer tracked && event.getEntity() instanceof ServerPlayer viewer) {
            ModMessages.sendToPlayer(new SyncPlayerDropStateS2CPacket(tracked.getId(), getPlayerState(tracked.getUUID())), viewer);
        }
    }
}
