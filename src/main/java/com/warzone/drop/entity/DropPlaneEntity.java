package com.warzone.drop.entity;

import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Транспортник C-130 (Warzone v2.4.0):
 * - Идеально плавный полёт на клиенте (60-240 FPS): lerpTo НЕ дёргает позицию между кадрами,
 *   а плавная коррекция и монотонный clientPhaseTicks гарантируют нулевые микрофризы и рывки
 *   как в кат-сцене, так и во время свободного полёта над картой!
 */
public class DropPlaneEntity extends Entity {
    public static final int PHASE_BOARDING = 0;
    public static final int PHASE_TAKEOFF = 1;
    public static final int PHASE_MISSILE_CUTSCENE = 2;
    public static final int PHASE_APPROACH = 3;
    public static final int PHASE_CARGO_BAY_INTRO = 4;
    public static final int PHASE_DROP_OPEN = 5;
    public static final int PHASE_FLY_OFF = 6;

    public static final int TAKEOFF_DURATION = 90;
    public static final int MISSILE_DURATION = GasMissileEntity.TOTAL_TICKS;
    public static final int APPROACH_DURATION = 95;
    public static final int CARGO_INTRO_DURATION = 90;

    private static final EntityDataAccessor<Float> START_X = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_X = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Z = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BOARDING_MAX_TICKS = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RAMP_OPEN = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH_DEG = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GREEN_LIGHT = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AUTO_PARACHUTE = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> MISSILE_ENTITY_ID = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.INT);

    // Клиентские плавные переменные для 60-240 FPS рендера без сетевых рывков
    public float prevRampOpen = 0.0F;
    public float smoothRampOpen = 0.0F;
    public float prevPitchDeg = 0.0F;
    public float smoothPitchDeg = 0.0F;
    public float prevClientPhaseTicks = 0.0F;
    public float clientPhaseTicks = 0.0F;
    private int lastClientPhase = -1;

    // Буфер серверной позиции из lerpTo — применяется ТОЛЬКО плавно внутри tick()!
    private boolean hasServerPos = false;
    private double serverSyncX, serverSyncY, serverSyncZ;
    private float serverSyncYaw;

    private static final double[] ENGINE_X_OFFSETS = {-12.0, -6.6, 6.6, 12.0};
    private final List<UUID> pendingParticipants = new ArrayList<>();
    private int flyOffTicks = 0;

    public DropPlaneEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configureFlight(Vec3 start, Vec3 end, float speedBlocksPerTick, boolean autoParachute,
                                boolean fullIntroSequence, int boardingSeconds,
                                Vec3 runwayOrigin, float runwayYaw, List<ServerPlayer> participants) {
        this.entityData.set(START_X, (float) start.x);
        this.entityData.set(START_Y, (float) start.y);
        this.entityData.set(START_Z, (float) start.z);
        this.entityData.set(END_X, (float) end.x);
        this.entityData.set(END_Z, (float) end.z);
        this.entityData.set(SPEED, Math.max(0.1F, speedBlocksPerTick));
        this.entityData.set(AUTO_PARACHUTE, autoParachute);
        this.entityData.set(GREEN_LIGHT, false);
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(MISSILE_ENTITY_ID, -1);

        this.pendingParticipants.clear();
        for (ServerPlayer sp : participants) {
            this.pendingParticipants.add(sp.getUUID());
        }

        if (fullIntroSequence) {
            this.entityData.set(PHASE, PHASE_BOARDING);
            this.entityData.set(PHASE_TICKS, 0);
            this.entityData.set(BOARDING_MAX_TICKS, Math.max(20, boardingSeconds * 20));
            this.entityData.set(RAMP_OPEN, 1.0F);

            this.setPos(runwayOrigin.x, runwayOrigin.y, runwayOrigin.z);
            this.xo = runwayOrigin.x;
            this.yo = runwayOrigin.y;
            this.zo = runwayOrigin.z;
            this.setYRot(runwayYaw);
            this.yRotO = runwayYaw;
        } else {
            positionForCloudApproach();
        }
    }

    private void positionForCloudApproach() {
        Vec3 start = getStartPos();
        Vec3 dir = getFlightDirection();
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        double approachDist = (APPROACH_DURATION + CARGO_INTRO_DURATION) * getFlightSpeed();
        Vec3 spawnPos = start.subtract(dir.scale(approachDist));

        this.entityData.set(PHASE, PHASE_APPROACH);
        this.entityData.set(PHASE_TICKS, 0);
        this.entityData.set(RAMP_OPEN, 0.0F);
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(GREEN_LIGHT, false);

        this.setPos(spawnPos.x, start.y, spawnPos.z);
        this.xo = spawnPos.x;
        this.yo = start.y;
        this.zo = spawnPos.z;
        this.setYRot(yaw);
        this.yRotO = yaw;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(START_X, 0.0F);
        this.entityData.define(START_Y, 235.0F);
        this.entityData.define(START_Z, -200.0F);
        this.entityData.define(END_X, 0.0F);
        this.entityData.define(END_Z, 200.0F);
        this.entityData.define(SPEED, 1.4F);
        this.entityData.define(PHASE, PHASE_APPROACH);
        this.entityData.define(PHASE_TICKS, 0);
        this.entityData.define(BOARDING_MAX_TICKS, 200);
        this.entityData.define(RAMP_OPEN, 0.0F);
        this.entityData.define(PITCH_DEG, 0.0F);
        this.entityData.define(GREEN_LIGHT, false);
        this.entityData.define(AUTO_PARACHUTE, true);
        this.entityData.define(MISSILE_ENTITY_ID, -1);
    }

    public Vec3 getStartPos() { return new Vec3(entityData.get(START_X), entityData.get(START_Y), entityData.get(START_Z)); }
    public Vec3 getEndPos() { return new Vec3(entityData.get(END_X), entityData.get(START_Y), entityData.get(END_Z)); }
    public float getFlightSpeed() { return entityData.get(SPEED); }
    public int getPhase() { return entityData.get(PHASE); }
    public int getPhaseTicks() { return entityData.get(PHASE_TICKS); }
    public int getBoardingMaxTicks() { return entityData.get(BOARDING_MAX_TICKS); }
    public float getRampOpen() { return entityData.get(RAMP_OPEN); }
    public float getPitchDeg() { return entityData.get(PITCH_DEG); }
    public boolean isGreenLight() { return entityData.get(GREEN_LIGHT); }
    public boolean isAutoParachute() { return entityData.get(AUTO_PARACHUTE); }
    public int getMissileEntityId() { return entityData.get(MISSILE_ENTITY_ID); }

    public float getSmoothPhaseTicks(float partialTick) {
        return Mth.lerp(partialTick, this.prevClientPhaseTicks, this.clientPhaseTicks);
    }

    public Vec3 getFlightDirection() {
        Vec3 diff = getEndPos().subtract(getStartPos());
        Vec3 flat = new Vec3(diff.x, 0.0, diff.z);
        return flat.lengthSqr() > 0.001 ? flat.normalize() : new Vec3(0, 0, 1);
    }

    public float getRouteProgress() {
        Vec3 start = getStartPos();
        Vec3 end = getEndPos();
        Vec3 route = new Vec3(end.x - start.x, 0, end.z - start.z);
        double totalLen = route.length();
        if (totalLen < 1.0) return 0.0F;
        Vec3 dir = route.scale(1.0 / totalLen);
        Vec3 cur = new Vec3(this.getX() - start.x, 0, this.getZ() - start.z);
        return (float) Mth.clamp(cur.dot(dir) / totalLen, 0.0, 1.0);
    }

    public Vec3 localToWorld(double localRight, double localUp, double localForward) {
        return localToWorldAt(this.position(), this.getYRot(), localRight, localUp, localForward);
    }

    public Vec3 localToWorldInterpolated(float partialTick, double localRight, double localUp, double localForward) {
        Vec3 interpPos = new Vec3(
                Mth.lerp(partialTick, this.xo, this.getX()),
                Mth.lerp(partialTick, this.yo, this.getY()),
                Mth.lerp(partialTick, this.zo, this.getZ())
        );
        float interpYaw = Mth.rotLerp(partialTick, this.yRotO, this.getYRot());
        return localToWorldAt(interpPos, interpYaw, localRight, localUp, localForward);
    }

    public static Vec3 localToWorldAt(Vec3 origin, float yawDeg, double localRight, double localUp, double localForward) {
        double yawRad = Math.toRadians(yawDeg);
        double fwdX = -Math.sin(yawRad);
        double fwdZ = Math.cos(yawRad);
        double rightX = -fwdZ;
        double rightZ = fwdX;
        return new Vec3(
                origin.x + rightX * localRight + fwdX * localForward,
                origin.y + localUp,
                origin.z + rightZ * localRight + fwdZ * localForward
        );
    }

    /**
     * НИКОГДА не дёргаем позицию самолёта асинхронно между кадрами!
     * Только сохраняем серверную координату, а применяем мягкую подтяжку внутри tick(),
     * сохраняя идеально равномерную скорость между xo -> x на 60-240 FPS!
     */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.serverSyncX = x;
        this.serverSyncY = y;
        this.serverSyncZ = z;
        this.serverSyncYaw = yRot;
        this.hasServerPos = true;

        // Только при огромном телепорте смены фазы (>36 блоков) мгновенно переносим без рывка растяжки
        if (this.position().distanceToSqr(x, y, z) > 36.0 * 36.0) {
            this.setPos(x, y, z);
            this.xo = x;
            this.yo = y;
            this.zo = z;
            this.setYRot(yRot);
            this.yRotO = yRot;
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();

        int phase = getPhase();

        // Плавный монотонный счётчик фазы на клиенте (без зависаний и скачков +2 от сетевого джиттера!)
        if (this.level().isClientSide) {
            int syncedTicks = getPhaseTicks();
            if (phase != lastClientPhase) {
                lastClientPhase = phase;
                clientPhaseTicks = syncedTicks;
                prevClientPhaseTicks = syncedTicks;
                // При переходе в PHASE_APPROACH синхронизируем стартовую точку сразу
                if (phase == PHASE_APPROACH && hasServerPos) {
                    this.setPos(serverSyncX, serverSyncY, serverSyncZ);
                    this.xo = serverSyncX;
                    this.yo = serverSyncY;
                    this.zo = serverSyncZ;
                    this.setYRot(serverSyncYaw);
                    this.yRotO = serverSyncYaw;
                }
            } else {
                prevClientPhaseTicks = clientPhaseTicks;
                clientPhaseTicks += 1.0F;
                float drift = syncedTicks - clientPhaseTicks;
                if (Math.abs(drift) > 4.0F) {
                    clientPhaseTicks += drift * 0.25F;
                }
            }
        }

        // Плавная интерполяция угла рампы и тангажа
        this.prevRampOpen = this.smoothRampOpen;
        this.smoothRampOpen = Mth.lerp(0.28F, this.smoothRampOpen, getRampOpen());
        this.prevPitchDeg = this.smoothPitchDeg;
        this.smoothPitchDeg = Mth.lerp(0.22F, this.smoothPitchDeg, getPitchDeg());

        if (phase == PHASE_BOARDING) {
            if (this.level().isClientSide && hasServerPos) {
                this.setPos(
                        Mth.lerp(0.25, this.getX(), serverSyncX),
                        Mth.lerp(0.25, this.getY(), serverSyncY),
                        Mth.lerp(0.25, this.getZ(), serverSyncZ)
                );
                this.setYRot(Mth.rotLerp(0.25F, this.getYRot(), serverSyncYaw));
            }
        } else if (phase == PHASE_TAKEOFF) {
            float pT = this.level().isClientSide ? clientPhaseTicks : getPhaseTicks();
            float t = Mth.clamp(pT / (float) TAKEOFF_DURATION, 0.0F, 1.0F);
            float ease = t * t * (3.0F - 2.0F * t);
            double yawRad = Math.toRadians(this.getYRot());
            Vec3 fwd = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
            double spd = 0.12 + ease * 1.95;
            double climb = t > 0.25F ? Math.pow((t - 0.25F) / 0.75F, 1.55) * 1.65 : 0.0;
            this.setPos(this.getX() + fwd.x * spd, this.getY() + climb, this.getZ() + fwd.z * spd);
        } else if (phase == PHASE_MISSILE_CUTSCENE) {
            Entity mEnt = this.level().getEntity(getMissileEntityId());
            if (mEnt instanceof GasMissileEntity m) {
                this.setPos(m.getX(), Math.max(this.entityData.get(START_Y), m.getY() + 65.0), m.getZ());
            }
        } else {
            // Идеально равномерный крейсерский полёт вдоль маршрута (как в кат-сцене, так и в игре!)
            Vec3 dir = getFlightDirection();
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            this.setYRot(yaw);
            double nx = this.getX() + dir.x * getFlightSpeed();
            double ny = this.entityData.get(START_Y);
            double nz = this.getZ() + dir.z * getFlightSpeed();

            // На клиенте мягко компенсируем только заметное расхождение с сервером (никогда не тянем назад на 1-тиковый пинг!)
            if (this.level().isClientSide && hasServerPos) {
                double errX = serverSyncX - nx;
                double errZ = serverSyncZ - nz;
                double errSq = errX * errX + errZ * errZ;
                if (errSq > 16.0) {
                    nx += errX * 0.12;
                    nz += errZ * 0.12;
                }
            }
            this.setPos(nx, ny, nz);
        }

        if (this.level().isClientSide) {
            tickClientParticles(phase);
        } else {
            tickServer((ServerLevel) this.level(), phase);
        }
    }

    private void tickClientParticles(int phase) {
        // Лёгкий инверсионный след от винтов раз в 4 тика (без сетевых пакетов и без просадки FPS!)
        if (phase != PHASE_MISSILE_CUTSCENE && phase != PHASE_BOARDING && this.tickCount % 4 == 0) {
            for (int i = (this.tickCount / 4) % 2; i < ENGINE_X_OFFSETS.length; i += 2) {
                Vec3 eng = localToWorld(ENGINE_X_OFFSETS[i], 2.55, -0.8);
                this.level().addParticle(ParticleTypes.CLOUD, eng.x, eng.y, eng.z, 0.0, 0.0, 0.0);
            }
        }
        // Чистые лёгкие облака перед крыльями при выходе из-за облаков (без тяжёлого кострового дыма!)
        if (phase == PHASE_APPROACH && clientPhaseTicks < 64.0F && this.tickCount % 3 == 0) {
            for (int i = 0; i < 2; i++) {
                double rx = (this.random.nextDouble() - 0.5) * 30.0;
                double ry = (this.random.nextDouble() - 0.5) * 6.0 + 1.5;
                double rf = 10.0 + this.random.nextDouble() * 12.0;
                Vec3 cp = localToWorld(rx, ry, rf);
                this.level().addParticle(ParticleTypes.CLOUD, cp.x, cp.y, cp.z, 0.0, 0.0, 0.0);
            }
        }
    }

    private void tickServer(ServerLevel sl, int phase) {
        int pTicks = getPhaseTicks() + 1;
        this.entityData.set(PHASE_TICKS, pTicks);



        if (phase == PHASE_BOARDING) {
            int maxBoard = getBoardingMaxTicks();
            int left = maxBoard - pTicks;

            Vec3 rampZone = localToWorld(0.0, 0.5, -7.2);
            for (UUID uid : pendingParticipants) {
                ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
                if (sp != null && sp.level() == sl && sp.getVehicle() != this) {
                    if (sp.position().distanceToSqr(rampZone) < 28.0 || sp.position().distanceToSqr(this.position()) < 22.0) {
                        boardPlayer(sp);
                    } else if (left % 20 == 0 && left > 0) {
                        sp.displayClientMessage(Component.literal(
                                String.format("§e[ПОГРУЗКА НА C-130] §fЗайдите на рампу! Старт через §a%d сек.", left / 20)), true);
                    }
                }
            }

            if (left <= 30 && left > 0) {
                if (left == 30) {
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.RAMP_OPEN.get(), SoundSource.PLAYERS, 1.2F, 0.65F);
                }
                this.entityData.set(RAMP_OPEN, Mth.clamp(left / 30.0F, 0.0F, 1.0F));
            }

            if (pTicks >= maxBoard) {
                for (UUID uid : pendingParticipants) {
                    ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
                    if (sp != null && sp.level() == sl && sp.getVehicle() != this) {
                        boardPlayer(sp);
                    }
                }
                this.entityData.set(RAMP_OPEN, 0.0F);
                spawnGasMissileCutscene(sl);
                this.entityData.set(PHASE, PHASE_MISSILE_CUTSCENE);
                this.entityData.set(PHASE_TICKS, 0);
                this.entityData.set(PITCH_DEG, 0.0F);
            }
        } else if (phase == PHASE_TAKEOFF) {
            float t = Mth.clamp(pTicks / (float) TAKEOFF_DURATION, 0.0F, 1.0F);
            float climbT = Mth.clamp((t - 0.24F) / 0.45F, 0.0F, 1.0F);
            float smoothClimb = climbT * climbT * (3.0F - 2.0F * climbT);
            this.entityData.set(PITCH_DEG, -smoothClimb * 19.0F);



            if (pTicks >= TAKEOFF_DURATION) {
                spawnGasMissileCutscene(sl);
                this.entityData.set(PHASE, PHASE_MISSILE_CUTSCENE);
                this.entityData.set(PHASE_TICKS, 0);
                this.entityData.set(PITCH_DEG, 0.0F);
            }
        } else if (phase == PHASE_MISSILE_CUTSCENE) {
            if (pTicks >= MISSILE_DURATION) {
                this.entityData.set(MISSILE_ENTITY_ID, -1);
                positionForCloudApproach();
            }
        } else if (phase == PHASE_APPROACH) {

            if (pTicks >= APPROACH_DURATION) {
                this.entityData.set(PHASE, PHASE_CARGO_BAY_INTRO);
                this.entityData.set(PHASE_TICKS, 0);
            }
        } else if (phase == PHASE_CARGO_BAY_INTRO) {
            if (pTicks == 15) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.RAMP_OPEN.get(), SoundSource.PLAYERS, 1.2F, 0.55F);
            }
            if (pTicks >= 15 && pTicks <= 75) {
                float u = Mth.clamp((pTicks - 15) / 60.0F, 0.0F, 1.0F);
                this.entityData.set(RAMP_OPEN, u * u * (3.0F - 2.0F * u));
            }
            if (pTicks == 28 || pTicks == 50 || pTicks == 72) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.RED_BEEP.get(), SoundSource.PLAYERS, 0.9F, 0.72F);
            }
            if (pTicks >= CARGO_INTRO_DURATION) {
                this.entityData.set(PHASE, PHASE_DROP_OPEN);
                this.entityData.set(PHASE_TICKS, 0);
                this.entityData.set(RAMP_OPEN, 1.0F);
                this.entityData.set(GREEN_LIGHT, true);

                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.GREEN_HORN.get(), SoundSource.PLAYERS, 1.35F, 1.0F);

                for (Entity pass : this.getPassengers()) {
                    if (pass instanceof ServerPlayer sp) {
                        sp.displayClientMessage(Component.literal("§a[ЗЕЛЁНЫЙ СВЕТ!] §fНажмите §e[ПРОБЕЛ]§f чтобы выпрыгнуть!"), true);
                    }
                }
            }
        } else if (phase == PHASE_DROP_OPEN) {
            Vec3 start = getStartPos();
            Vec3 end = getEndPos();
            Vec3 dir = getFlightDirection();
            double totalDist = new Vec3(end.x - start.x, 0, end.z - start.z).length();
            double traveled = new Vec3(this.getX() - start.x, 0, this.getZ() - start.z).dot(dir);

            if (traveled >= totalDist || this.getPassengers().isEmpty()) {
                List<Entity> remaining = new ArrayList<>(this.getPassengers());
                for (Entity e : remaining) {
                    if (e instanceof ServerPlayer sp) DropManager.ejectPlayerFromPlane(sp, this);
                }
                this.entityData.set(PHASE, PHASE_FLY_OFF);
                this.entityData.set(PHASE_TICKS, 0);
                flyOffTicks = 0;
            }
        } else if (phase == PHASE_FLY_OFF) {
            flyOffTicks++;
            this.entityData.set(RAMP_OPEN, Math.max(0.0F, getRampOpen() - 0.025F));
            if (flyOffTicks > 120) {
                DropManager.clearPlaneIfMatches(this);
                this.discard();
            }
        }
    }

    private void boardPlayer(ServerPlayer sp) {
        sp.fallDistance = 0.0F;
        sp.teleportTo(this.getX(), this.getY() + 0.5, this.getZ());
        sp.startRiding(this, true);
        sp.displayClientMessage(Component.literal("§a[НА БОРТУ] §fОжидайте старта высадки!"), true);
    }

    private void spawnGasMissileCutscene(ServerLevel sl) {
        Vec3 start = getStartPos();
        Vec3 end = getEndPos();
        double fallbackX = (start.x + end.x) * 0.5;
        double fallbackZ = (start.z + end.z) * 0.5;

        double impactX = GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : fallbackX;
        double impactZ = GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : fallbackZ;

        Vec3 flightDir = getFlightDirection();
        double launchX = impactX - flightDir.x * 52.0 - flightDir.z * 58.0;
        double launchZ = impactZ - flightDir.z * 52.0 + flightDir.x * 58.0;

        sl.getChunk((int) launchX >> 4, (int) launchZ >> 4);
        sl.getChunk((int) impactX >> 4, (int) impactZ >> 4);

        int launchY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) launchX, (int) launchZ);
        int impactY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) impactX, (int) impactZ);
        if (launchY < sl.getMinBuildHeight() + 10) launchY = 72;
        if (impactY < sl.getMinBuildHeight() + 10) impactY = 72;

        GasMissileEntity missile = ModEntities.GAS_MISSILE.get().create(sl);
        if (missile != null) {
            missile.configure(new Vec3(launchX, launchY, launchZ), new Vec3(impactX, impactY, impactZ), true);
            sl.addFreshEntity(missile);
            this.entityData.set(MISSILE_ENTITY_ID, missile.getId());
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) { return this.getPassengers().size() < 24; }
    @Override
    public boolean shouldRiderSit() { return false; }
    @Override
    public boolean dismountsUnderwater() { return false; }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!this.hasPassenger(passenger)) return;
        List<Entity> passengers = this.getPassengers();
        int idx = passengers.indexOf(passenger);
        if (idx < 0) idx = 0;

        int row = idx / 2;
        boolean rightSide = (idx % 2 == 0);
        double localRight = rightSide ? 1.28 : -1.28;
        double localFwd = 2.8 - row * 1.45;
        if (localFwd < -3.4) localFwd = -3.4 + (idx % 5) * 0.4;

        Vec3 worldPos = localToWorld(localRight, 0.08, localFwd);
        callback.accept(passenger, worldPos.x, worldPos.y, worldPos.z);

        int phase = getPhase();
        if (phase < PHASE_DROP_OPEN) {
            float faceRampYaw = Mth.wrapDegrees(this.getYRot() + (rightSide ? -135.0F : 135.0F));
            passenger.setYRot(faceRampYaw);
            passenger.setYHeadRot(faceRampYaw);
            passenger.yRotO = faceRampYaw;
            if (passenger instanceof LivingEntity living) {
                living.yBodyRot = faceRampYaw;
                living.yBodyRotO = faceRampYaw;
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSq) { return distanceSq < 700.0 * 700.0; }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
