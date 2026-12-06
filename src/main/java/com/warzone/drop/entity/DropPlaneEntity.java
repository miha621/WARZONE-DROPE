package com.warzone.drop.entity;

import com.warzone.drop.data.DropManager;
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
 * Транспортник C-130 (Warzone v2.0.0) с полной 4-этапной катсценой:
 * - PHASE_BOARDING (0): стоит на земле с опущенной рампой, игроки грузятся на борт по таймеру.
 * - PHASE_TAKEOFF (1): рампа закрывается, разгон с рёвом двигателей и взлёт в небо.
 * - PHASE_MISSILE_CUTSCENE (2): пуск баллистической ракеты -> падение -> взрыв -> выброс зелёного газа!
 * - PHASE_APPROACH (3): вылет C-130 из-за облаков с рёвом двигателей.
 * - PHASE_CARGO_BAY_INTRO (4): камера в грузовом отсеке, рампа открывается, мигает красный свет.
 * - PHASE_DROP_OPEN (5): зелёный свет и горн — свободный выбор момента прыжка [ПРОБЕЛ]!
 * - PHASE_FLY_OFF (6): авто-высадка оставшихся и уход самолёта вдаль.
 */
public class DropPlaneEntity extends Entity {
    public static final int PHASE_BOARDING = 0;
    public static final int PHASE_TAKEOFF = 1;
    public static final int PHASE_MISSILE_CUTSCENE = 2;
    public static final int PHASE_APPROACH = 3;
    public static final int PHASE_CARGO_BAY_INTRO = 4;
    public static final int PHASE_DROP_OPEN = 5;
    public static final int PHASE_FLY_OFF = 6;

    public static final int TAKEOFF_DURATION = 80;        // 4.0 сек взлёта
    public static final int MISSILE_DURATION = 140;       // 7.0 сек пуска, падения и взрыва ракеты + газа
    public static final int APPROACH_DURATION = 90;       // 4.5 сек вылета C-130 из-за облаков
    public static final int CARGO_INTRO_DURATION = 85;    // 4.25 сек катсцены в грузовом отсеке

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

    private final List<UUID> pendingParticipants = new ArrayList<>();
    private Vec3 takeoffOrigin = Vec3.ZERO;
    private float takeoffYaw = 0.0F;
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
        this.entityData.set(SPEED, Mth.clamp(speedBlocksPerTick, 0.5F, 3.5F));
        this.entityData.set(AUTO_PARACHUTE, autoParachute);
        this.entityData.set(GREEN_LIGHT, false);
        this.entityData.set(PITCH_DEG, 0.0F);
        this.entityData.set(MISSILE_ENTITY_ID, -1);

        this.pendingParticipants.clear();
        for (ServerPlayer sp : participants) {
            this.pendingParticipants.add(sp.getUUID());
        }
        this.takeoffOrigin = runwayOrigin;
        this.takeoffYaw = runwayYaw;

        if (fullIntroSequence) {
            // Начинаем на земле/взлётной площадке с открытой рампой и таймером погрузки
            this.entityData.set(PHASE, PHASE_BOARDING);
            this.entityData.set(PHASE_TICKS, 0);
            this.entityData.set(BOARDING_MAX_TICKS, Math.max(60, boardingSeconds * 20));
            this.entityData.set(RAMP_OPEN, 1.0F);

            this.setPos(runwayOrigin.x, runwayOrigin.y, runwayOrigin.z);
            this.xo = runwayOrigin.x;
            this.yo = runwayOrigin.y;
            this.zo = runwayOrigin.z;
            this.setYRot(runwayYaw);
            this.yRotO = runwayYaw;
        } else {
            // Быстрый старт — сразу вылет C-130 из-за облаков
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

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();

        int phase = getPhase();

        // Движение самолёта зависит от фазы
        if (phase == PHASE_BOARDING) {
            // Стоит на земле с опущенной рампой
        } else if (phase == PHASE_TAKEOFF) {
            float t = Mth.clamp(getPhaseTicks() / (float) TAKEOFF_DURATION, 0.0F, 1.0F);
            double yawRad = Math.toRadians(this.getYRot());
            Vec3 fwd = new Vec3(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
            double spd = 0.25 + t * t * 1.95;
            double climb = t > 0.30F ? Math.pow((t - 0.30F) / 0.70F, 1.4) * 1.65 : 0.0;
            this.setPos(this.getX() + fwd.x * spd, this.getY() + climb, this.getZ() + fwd.z * spd);
        } else if (phase == PHASE_MISSILE_CUTSCENE) {
            // Держим самолёт высоко над зоной высадки во время катсцены ракеты
            Vec3 start = getStartPos();
            Vec3 dir = getFlightDirection();
            double approachDist = (APPROACH_DURATION + CARGO_INTRO_DURATION) * getFlightSpeed();
            Vec3 hold = start.subtract(dir.scale(approachDist));
            this.setPos(hold.x, start.y, hold.z);
        } else {
            // Обычный крейсерский полёт вдоль маршрута высадки
            Vec3 dir = getFlightDirection();
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            this.setYRot(yaw);
            Vec3 next = this.position().add(dir.scale(getFlightSpeed()));
            this.setPos(next.x, this.entityData.get(START_Y), next.z);
        }

        if (!this.level().isClientSide) {
            tickServer((ServerLevel) this.level(), phase);
        }
    }

    private void tickServer(ServerLevel sl, int phase) {
        int pTicks = getPhaseTicks() + 1;
        this.entityData.set(PHASE_TICKS, pTicks);

        // Звуки двигателей (кроме фазы ракеты, где доминируют звуки ракеты и взрыва)
        if (phase != PHASE_MISSILE_CUTSCENE) {
            if (this.tickCount % 16 == 0) {
                float vol = (phase == PHASE_BOARDING) ? 0.85F : 1.6F;
                float pitch = (phase == PHASE_BOARDING) ? 0.36F : 0.48F;
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.ENGINE_ROAR.get(), SoundSource.AMBIENT, vol, pitch);
            }
            if (this.tickCount % 11 == 0 && phase != PHASE_BOARDING) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.PROP_PULSE.get(), SoundSource.AMBIENT, 1.15F, 0.56F);
            }
            if (this.tickCount % 2 == 0) {
                for (double rx : new double[]{-12.0, -6.6, 6.6, 12.0}) {
                    Vec3 eng = localToWorld(rx, 2.55, -0.8);
                    sl.sendParticles(ParticleTypes.CLOUD, eng.x, eng.y, eng.z, 1, 0.15, 0.12, 0.15, 0.01);
                }
            }
        }

        if (phase == PHASE_BOARDING) {
            int maxBoard = getBoardingMaxTicks();
            int left = maxBoard - pTicks;

            // Игроки, подошедшие к опущенной задней рампе, автоматически поднимаются в грузовой отсек!
            Vec3 rampZone = localToWorld(0.0, 0.5, -7.2);
            for (UUID uid : pendingParticipants) {
                ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
                if (sp != null && sp.level() == sl && sp.getVehicle() != this) {
                    if (sp.position().distanceToSqr(rampZone) < 28.0 || sp.position().distanceToSqr(this.position()) < 22.0) {
                        boardPlayer(sp);
                    } else if (left % 20 == 0 && left > 0) {
                        sp.displayClientMessage(Component.literal(
                                String.format("§e[ПОГРУЗКА НА C-130] §fЗайдите на рампу! Взлёт через §a%d сек.", left / 20)), true);
                    }
                }
            }

            // Закрываем рампу в последние 25 тиков перед взлётом
            if (left <= 25 && left > 0) {
                if (left == 25) {
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.RAMP_OPEN.get(), SoundSource.PLAYERS, 1.2F, 0.65F);
                }
                this.entityData.set(RAMP_OPEN, Mth.clamp(left / 25.0F, 0.0F, 1.0F));
            }

            if (pTicks >= maxBoard) {
                // Автоматическая посадка всех оставшихся участников перед взлётом
                for (UUID uid : pendingParticipants) {
                    ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
                    if (sp != null && sp.level() == sl && sp.getVehicle() != this) {
                        boardPlayer(sp);
                    }
                }
                this.entityData.set(RAMP_OPEN, 0.0F);
                this.entityData.set(PHASE, PHASE_TAKEOFF);
                this.entityData.set(PHASE_TICKS, 0);
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.GREEN_HORN.get(), SoundSource.PLAYERS, 1.2F, 0.8F);
            }
        } else if (phase == PHASE_TAKEOFF) {
            float t = Mth.clamp(pTicks / (float) TAKEOFF_DURATION, 0.0F, 1.0F);
            float pitch = t > 0.28F ? -Mth.clamp((t - 0.28F) / 0.45F, 0.0F, 1.0F) * 18.0F : 0.0F;
            this.entityData.set(PITCH_DEG, pitch);

            // Пыль и дым от двигателей при разгоне
            if (pTicks < 45) {
                Vec3 back = localToWorld(0.0, 0.4, -8.5);
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, back.x, back.y, back.z, 3, 2.2, 0.4, 2.2, 0.02);
            }

            if (pTicks >= TAKEOFF_DURATION) {
                // Переход к фазе пуска, падения и взрыва газовой ракеты!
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
            if (pTicks < 68) {
                for (int i = 0; i < 6; i++) {
                    double rx = (this.random.nextDouble() - 0.5) * 34.0;
                    double ry = (this.random.nextDouble() - 0.5) * 9.0 + 1.5;
                    double rf = 8.0 + this.random.nextDouble() * 14.0;
                    Vec3 cp = localToWorld(rx, ry, rf);
                    sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cp.x, cp.y, cp.z, 1, 0.9, 0.5, 0.9, 0.005);
                    sl.sendParticles(ParticleTypes.CLOUD, cp.x, cp.y, cp.z, 2, 1.2, 0.6, 1.2, 0.01);
                }
            }
            if (pTicks >= APPROACH_DURATION) {
                this.entityData.set(PHASE, PHASE_CARGO_BAY_INTRO);
                this.entityData.set(PHASE_TICKS, 0);
            }
        } else if (phase == PHASE_CARGO_BAY_INTRO) {
            if (pTicks == 15) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.RAMP_OPEN.get(), SoundSource.PLAYERS, 1.2F, 0.55F);
            }
            if (pTicks >= 15 && pTicks <= 70) {
                this.entityData.set(RAMP_OPEN, Mth.clamp((pTicks - 15) / 55.0F, 0.0F, 1.0F));
            }
            if (pTicks == 28 || pTicks == 48 || pTicks == 68) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.RED_BEEP.get(), SoundSource.PLAYERS, 0.9F, 0.72F);
            }
            if (pTicks >= CARGO_INTRO_DURATION) {
                this.entityData.set(PHASE, PHASE_DROP_OPEN);
                this.entityData.set(PHASE_TICKS, 0);
                this.entityData.set(RAMP_OPEN, 1.0F);
                this.entityData.set(GREEN_LIGHT, true);

                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.GREEN_HORN.get(), SoundSource.PLAYERS, 1.5F, 1.15F);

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
                    if (e instanceof ServerPlayer sp) {
                        DropManager.ejectPlayerFromPlane(sp, this);
                    }
                }
                this.entityData.set(PHASE, PHASE_FLY_OFF);
                this.entityData.set(PHASE_TICKS, 0);
                flyOffTicks = 0;
            }
        } else if (phase == PHASE_FLY_OFF) {
            flyOffTicks++;
            this.entityData.set(RAMP_OPEN, Math.max(0.0F, getRampOpen() - 0.03F));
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
        sp.displayClientMessage(Component.literal("§a[НА БОРТУ] §fОжидайте взлёта транспортника C-130!"), true);
    }

    private void spawnGasMissileCutscene(ServerLevel sl) {
        Vec3 start = getStartPos();
        Vec3 end = getEndPos();
        double midX = (start.x + end.x) * 0.5;
        double midZ = (start.z + end.z) * 0.5;
        double launchX = midX - 95.0;
        double launchZ = midZ - 55.0;

        int launchY = sl.getHeight(Heightmap.Types.WORLD_SURFACE, (int) launchX, (int) launchZ);
        int impactY = sl.getHeight(Heightmap.Types.WORLD_SURFACE, (int) midX, (int) midZ);
        if (launchY < 60) launchY = 72;
        if (impactY < 60) impactY = 72;

        GasMissileEntity missile = ModEntities.GAS_MISSILE.get().create(sl);
        if (missile != null) {
            missile.configure(new Vec3(launchX, launchY, launchZ), new Vec3(midX, impactY, midZ), true);
            sl.addFreshEntity(missile);
            this.entityData.set(MISSILE_ENTITY_ID, missile.getId());
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 24;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean dismountsUnderwater() {
        return false;
    }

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
    public boolean shouldRenderAtSqrDistance(double distanceSq) {
        return distanceSq < 700.0 * 700.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
