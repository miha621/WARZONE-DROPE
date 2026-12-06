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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Транспортный самолёт C-130 из Королевской Битвы (Warzone):
 * - Фаза 0 (APPROACH, 0..95 тиков): вылет из-за облаков с рёвом двигателей и плотными облаками вокруг крыльев.
 * - Фаза 1 (CARGO_BAY_INTRO, 95..185 тиков): камера переходит внутрь грузового отсека к отряду,
 *   задняя рампа плавно опускается, лампа мигает красным.
 * - Фаза 2 (DROP_OPEN): загорается зелёный свет и звучит горн — игроки сами выбирают момент прыжка!
 * - Фаза 3 (FLY_OFF): после конца траектории оставшиеся игроки автоматически высаживаются, самолёт улетает.
 */
public class DropPlaneEntity extends Entity {
    public static final int PHASE_APPROACH = 0;
    public static final int PHASE_CARGO_BAY_INTRO = 1;
    public static final int PHASE_DROP_OPEN = 2;
    public static final int PHASE_FLY_OFF = 3;

    public static final int APPROACH_DURATION = 95;       // 4.75 сек вылета из облаков
    public static final int CARGO_INTRO_DURATION = 90;    // 4.50 сек катсцены в грузовом отсеке

    private static final EntityDataAccessor<Float> START_X = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Y = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> START_Z = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_X = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> END_Z = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RAMP_OPEN = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> GREEN_LIGHT = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AUTO_PARACHUTE = SynchedEntityData.defineId(DropPlaneEntity.class, EntityDataSerializers.BOOLEAN);

    private int flyOffTicks = 0;

    public DropPlaneEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configureFlight(Vec3 start, Vec3 end, float speedBlocksPerTick, boolean autoParachute) {
        this.entityData.set(START_X, (float) start.x);
        this.entityData.set(START_Y, (float) start.y);
        this.entityData.set(START_Z, (float) start.z);
        this.entityData.set(END_X, (float) end.x);
        this.entityData.set(END_Z, (float) end.z);
        this.entityData.set(SPEED, Mth.clamp(speedBlocksPerTick, 0.5F, 3.5F));
        this.entityData.set(PHASE, PHASE_APPROACH);
        this.entityData.set(PHASE_TICKS, 0);
        this.entityData.set(RAMP_OPEN, 0.0F);
        this.entityData.set(GREEN_LIGHT, false);
        this.entityData.set(AUTO_PARACHUTE, autoParachute);

        Vec3 dir = getFlightDirection();
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        // Спавним самолёт чуть позади точки старта, чтобы он вышел точно на старт к моменту зелёного света!
        double approachDist = (APPROACH_DURATION + CARGO_INTRO_DURATION) * getFlightSpeed();
        Vec3 spawnPos = start.subtract(dir.scale(approachDist));
        this.setPos(spawnPos.x, start.y, spawnPos.z);
        this.xo = spawnPos.x;
        this.yo = start.y;
        this.zo = spawnPos.z;
        this.setYRot(yaw);
        this.yRotO = yaw;
        this.setXRot(0.0F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(START_X, 0.0F);
        this.entityData.define(START_Y, 240.0F);
        this.entityData.define(START_Z, -200.0F);
        this.entityData.define(END_X, 0.0F);
        this.entityData.define(END_Z, 200.0F);
        this.entityData.define(SPEED, 1.4F);
        this.entityData.define(PHASE, PHASE_APPROACH);
        this.entityData.define(PHASE_TICKS, 0);
        this.entityData.define(RAMP_OPEN, 0.0F);
        this.entityData.define(GREEN_LIGHT, false);
        this.entityData.define(AUTO_PARACHUTE, true);
    }

    public Vec3 getStartPos() {
        return new Vec3(this.entityData.get(START_X), this.entityData.get(START_Y), this.entityData.get(START_Z));
    }

    public Vec3 getEndPos() {
        return new Vec3(this.entityData.get(END_X), this.entityData.get(START_Y), this.entityData.get(END_Z));
    }

    public float getFlightSpeed() {
        return this.entityData.get(SPEED);
    }

    public int getPhase() {
        return this.entityData.get(PHASE);
    }

    public int getPhaseTicks() {
        return this.entityData.get(PHASE_TICKS);
    }

    public float getRampOpen() {
        return this.entityData.get(RAMP_OPEN);
    }

    public boolean isGreenLight() {
        return this.entityData.get(GREEN_LIGHT);
    }

    public boolean isAutoParachute() {
        return this.entityData.get(AUTO_PARACHUTE);
    }

    public Vec3 getFlightDirection() {
        Vec3 diff = getEndPos().subtract(getStartPos());
        Vec3 flat = new Vec3(diff.x, 0.0, diff.z);
        return flat.lengthSqr() > 0.001 ? flat.normalize() : new Vec3(0, 0, 1);
    }

    /**
     * Доля пройденного маршрута от точки старта (0.0) до финиша (1.0) для HUD-полосы маршрута.
     */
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

    /**
     * Переводит локальные координаты самолёта (право, верх, вперёд к носу) в мировые координаты.
     */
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

        Vec3 dir = getFlightDirection();
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        this.setYRot(yaw);

        float speed = getFlightSpeed();
        Vec3 next = this.position().add(dir.scale(speed));
        this.setPos(next.x, this.entityData.get(START_Y), next.z);

        // Серверная логика фаз, звуков двигателей, облаков и авто-высадки
        if (!this.level().isClientSide) {
            ServerLevel sl = (ServerLevel) this.level();
            int phase = getPhase();
            int pTicks = getPhaseTicks() + 1;
            this.entityData.set(PHASE_TICKS, pTicks);

            // Постоянный низкий рёв турбовинтовых двигателей
            if (this.tickCount % 16 == 0) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.ENGINE_ROAR.get(), SoundSource.AMBIENT, 1.6F, 0.48F);
            }
            if (this.tickCount % 11 == 0) {
                sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                        ModSounds.PROP_PULSE.get(), SoundSource.AMBIENT, 1.15F, 0.56F);
            }

            // Выхлоп и конденсационный след от 4 двигателей
            if (this.tickCount % 2 == 0) {
                for (double rx : new double[]{-12.0, -6.6, 6.6, 12.0}) {
                    Vec3 eng = localToWorld(rx, 2.55, -0.8);
                    sl.sendParticles(ParticleTypes.CLOUD, eng.x, eng.y, eng.z, 1, 0.15, 0.12, 0.15, 0.01);
                }
            }

            if (phase == PHASE_APPROACH) {
                // Плотные клубы облаков, через которые прорывается самолёт в начале катсцены!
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
                // Плавно опускаем грузовую рампу со звуком гидравлики
                if (pTicks == 15) {
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.RAMP_OPEN.get(), SoundSource.PLAYERS, 1.2F, 0.55F);
                }
                if (pTicks >= 15 && pTicks <= 75) {
                    float open = Mth.clamp((pTicks - 15) / 60.0F, 0.0F, 1.0F);
                    this.entityData.set(RAMP_OPEN, open);
                }
                // Красные предупреждающие сигналы перед прыжком
                if (pTicks == 30 || pTicks == 50 || pTicks == 70) {
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.RED_BEEP.get(), SoundSource.PLAYERS, 0.9F, 0.72F);
                }
                if (pTicks >= CARGO_INTRO_DURATION) {
                    this.entityData.set(PHASE, PHASE_DROP_OPEN);
                    this.entityData.set(PHASE_TICKS, 0);
                    this.entityData.set(RAMP_OPEN, 1.0F);
                    this.entityData.set(GREEN_LIGHT, true);

                    // Зелёный свет и горн высадки!
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.GREEN_HORN.get(), SoundSource.PLAYERS, 1.5F, 1.15F);

                    for (Entity pass : this.getPassengers()) {
                        if (pass instanceof ServerPlayer sp) {
                            sp.displayClientMessage(Component.literal("§a[ЗЕЛЁНЫЙ СВЕТ!] §fНажмите §e[ПРОБЕЛ]§f чтобы выпрыгнуть!"), true);
                        }
                    }
                }
            } else if (phase == PHASE_DROP_OPEN) {
                // Проверяем, долетел ли самолёт до конца маршрута высадки
                Vec3 start = getStartPos();
                Vec3 end = getEndPos();
                double totalDist = new Vec3(end.x - start.x, 0, end.z - start.z).length();
                double traveled = new Vec3(this.getX() - start.x, 0, this.getZ() - start.z).dot(dir);

                if (traveled >= totalDist || this.getPassengers().isEmpty()) {
                    // Автоматическая высадка всех оставшихся на борту игроков в конце маршрута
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
                // Закрываем рампу и улетаем вдаль
                float open = Math.max(0.0F, getRampOpen() - 0.03F);
                this.entityData.set(RAMP_OPEN, open);
                if (flyOffTicks > 120) {
                    DropManager.clearPlaneIfMatches(this);
                    this.discard();
                }
            }
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < 24;
    }

    @Override
    public boolean shouldRiderSit() {
        // Игроки СТОЯТ в полный рост в грузовом отсеке, как в Warzone!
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

        // Две аккуратные шеренги бойцов вдоль левого и правого борта грузового отсека
        int row = idx / 2;
        boolean rightSide = (idx % 2 == 0);
        double localRight = rightSide ? 1.28 : -1.28;
        double localFwd = 2.8 - row * 1.45;
        if (localFwd < -3.4) {
            localFwd = -3.4 + (idx % 5) * 0.4;
        }
        double localUp = 0.08;

        Vec3 worldPos = localToWorld(localRight, localUp, localFwd);
        callback.accept(passenger, worldPos.x, worldPos.y, worldPos.z);

        // Во время катсцены игроки стоят лицом к проходу и открывающейся рампе
        int phase = getPhase();
        if (phase == PHASE_APPROACH || phase == PHASE_CARGO_BAY_INTRO) {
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
        return distanceSq < 600.0 * 600.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("StartX")) {
            this.entityData.set(START_X, tag.getFloat("StartX"));
            this.entityData.set(START_Y, tag.getFloat("StartY"));
            this.entityData.set(START_Z, tag.getFloat("StartZ"));
            this.entityData.set(END_X, tag.getFloat("EndX"));
            this.entityData.set(END_Z, tag.getFloat("EndZ"));
            this.entityData.set(SPEED, tag.getFloat("Speed"));
            this.entityData.set(PHASE, tag.getInt("Phase"));
            this.entityData.set(AUTO_PARACHUTE, tag.getBoolean("AutoChute"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("StartX", this.entityData.get(START_X));
        tag.putFloat("StartY", this.entityData.get(START_Y));
        tag.putFloat("StartZ", this.entityData.get(START_Z));
        tag.putFloat("EndX", this.entityData.get(END_X));
        tag.putFloat("EndZ", this.entityData.get(END_Z));
        tag.putFloat("Speed", this.entityData.get(SPEED));
        tag.putInt("Phase", this.entityData.get(PHASE));
        tag.putBoolean("AutoChute", this.entityData.get(AUTO_PARACHUTE));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
