package com.warzone.drop.entity;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/**
 * 3D баллистическая газовая ракета, вылетающая из подземной шахты военного бункера:
 * - 0..36 тиков: раздвигаются бронестворки шахты бункера, мигают сирены, из шахты валит пар и огонь зажигания.
 * - 36..130 тиков: ракета вертикально вырывается из шахты бункера по гладкой кубической кривой Безье
 *   и пикирует точно в настроенный в Генераторе зоны центр карты!
 * - 130..175 тиков: взрыв (без разрушения блоков!) в центре зоны, выброс зелёного газа и запуск сужающейся зоны!
 */
public class GasMissileEntity extends Entity {
    public static final int SILO_OPEN_TICKS = 36;    // 1.8 сек открытие створок шахты бункера + зажигание
    public static final int IMPACT_TICK = 130;       // 6.5 сек: удар в центр настроенной зоны
    public static final int TOTAL_TICKS = 175;       // 8.75 сек общая длительность катсцены бункера и взрыва

    public static final DustParticleOptions TOXIC_GREEN =
            new DustParticleOptions(new Vector3f(0.18F, 0.94F, 0.28F), 3.6F);
    public static final DustParticleOptions TOXIC_YELLOW =
            new DustParticleOptions(new Vector3f(0.62F, 0.96F, 0.18F), 3.0F);

    private static final EntityDataAccessor<Float> LAUNCH_X = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LAUNCH_Y = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LAUNCH_Z = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> IMPACT_X = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> IMPACT_Y = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> IMPACT_Z = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> AGE_TICKS = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EXPLODED = SynchedEntityData.defineId(GasMissileEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean triggerZoneOnImpact = true;
    public float clientAgeSmooth = 0.0F;

    public GasMissileEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(Vec3 launchPos, Vec3 impactPos, boolean triggerZone) {
        this.entityData.set(LAUNCH_X, (float) launchPos.x);
        this.entityData.set(LAUNCH_Y, (float) launchPos.y);
        this.entityData.set(LAUNCH_Z, (float) launchPos.z);
        this.entityData.set(IMPACT_X, (float) impactPos.x);
        this.entityData.set(IMPACT_Y, (float) impactPos.y);
        this.entityData.set(IMPACT_Z, (float) impactPos.z);
        this.entityData.set(AGE_TICKS, 0);
        this.entityData.set(EXPLODED, false);
        this.triggerZoneOnImpact = triggerZone;

        this.setPos(launchPos.x, launchPos.y, launchPos.z);
        this.xo = launchPos.x;
        this.yo = launchPos.y;
        this.zo = launchPos.z;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LAUNCH_X, 0.0F);
        this.entityData.define(LAUNCH_Y, 80.0F);
        this.entityData.define(LAUNCH_Z, 0.0F);
        this.entityData.define(IMPACT_X, 80.0F);
        this.entityData.define(IMPACT_Y, 80.0F);
        this.entityData.define(IMPACT_Z, 0.0F);
        this.entityData.define(AGE_TICKS, 0);
        this.entityData.define(EXPLODED, false);
    }

    public Vec3 getLaunchPos() { return new Vec3(entityData.get(LAUNCH_X), entityData.get(LAUNCH_Y), entityData.get(LAUNCH_Z)); }
    public Vec3 getImpactPos() { return new Vec3(entityData.get(IMPACT_X), entityData.get(IMPACT_Y), entityData.get(IMPACT_Z)); }
    public int getAgeTicks() { return entityData.get(AGE_TICKS); }
    public boolean isExploded() { return entityData.get(EXPLODED); }

    /**
     * Плавный прогресс открытия бронестворок шахты бункера (0.0 = закрыты, 1.0 = полностью раздвинуты).
     */
    public float getDoorOpenProgress(float smoothAge) {
        float u = Mth.clamp((smoothAge - 2.0F) / 26.0F, 0.0F, 1.0F);
        return u * u * (3.0F - 2.0F * u);
    }

    /**
     * Непрерывная гладкая траектория: сначала вертикальный подъём из подземной шахты бункера,
     * затем плавный выход на высокую баллистическую дугу (кубическая кривая Безье) точно в центр зоны!
     */
    public Vec3 samplePosition(float smoothAge) {
        Vec3 launch = getLaunchPos();
        Vec3 impact = getImpactPos();

        if (smoothAge <= SILO_OPEN_TICKS) {
            // Внутри шахты бункера: в последние 14 тиков начинает плавно выходить на поверхность
            float prep = Mth.clamp((smoothAge - 22.0F) / 14.0F, 0.0F, 1.0F);
            float lift = prep * prep * 2.5F;
            return new Vec3(launch.x, launch.y - 6.8 + lift, launch.z);
        }

        float u = Mth.clamp((smoothAge - SILO_OPEN_TICKS) / (float) (IMPACT_TICK - SILO_OPEN_TICKS), 0.0F, 1.0F);
        // Мягкий разгон при выходе из шахты + ускорение в пикировании
        float s = u * u * (2.25F - 1.25F * u);
        float inv = 1.0F - s;

        // 4 контрольные точки кубической кривой Безье:
        // P0 -> P1 строго вертикальный вектор вверх (вылет ровно из шахты бункера без задевания стенок!)
        double p0x = launch.x, p0y = launch.y - 4.3, p0z = launch.z;
        double p1x = launch.x, p1y = launch.y + 102.0, p1z = launch.z;
        double p2x = Mth.lerp(0.76, launch.x, impact.x);
        double p2y = Math.max(launch.y, impact.y) + 142.0;
        double p2z = Mth.lerp(0.76, launch.z, impact.z);
        double p3x = impact.x, p3y = impact.y, p3z = impact.z;

        double b0 = inv * inv * inv;
        double b1 = 3.0 * inv * inv * s;
        double b2 = 3.0 * inv * s * s;
        double b3 = s * s * s;

        return new Vec3(
                b0 * p0x + b1 * p1x + b2 * p2x + b3 * p3x,
                b0 * p0y + b1 * p1y + b2 * p2y + b3 * p3y,
                b0 * p0z + b1 * p1z + b2 * p2z + b3 * p3z
        );
    }

    public Vec3 sampleVelocity(float smoothAge) {
        if (smoothAge <= SILO_OPEN_TICKS + 1.0F) {
            return new Vec3(0.0, 1.0, 0.0); // Внутри шахты ракета стоит строго вертикально носом вверх!
        }
        Vec3 p0 = samplePosition(Math.max(SILO_OPEN_TICKS, smoothAge - 0.5F));
        Vec3 p1 = samplePosition(Math.min(IMPACT_TICK, smoothAge + 0.5F));
        Vec3 v = p1.subtract(p0);
        return v.lengthSqr() > 0.00001 ? v : new Vec3(0.0, 1.0, 0.0);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        // Клиент идеально плавно интерполирует траекторию локально
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();

        if (this.level().isClientSide) {
            int syncedAge = getAgeTicks();
            if (Math.abs(clientAgeSmooth - syncedAge) > 4.0F) {
                clientAgeSmooth = syncedAge;
            } else {
                clientAgeSmooth = Mth.lerp(0.5F, clientAgeSmooth + 1.0F, syncedAge);
            }
            if (!isExploded()) {
                Vec3 pos = samplePosition(clientAgeSmooth);
                Vec3 vel = sampleVelocity(clientAgeSmooth);
                this.setPosRaw(pos.x, pos.y, pos.z);
                double horiz = Math.hypot(vel.x, vel.z);
                this.setYRot((float) Math.toDegrees(Math.atan2(-vel.x, vel.z)));
                this.setXRot((float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz))));
            }
            return;
        }

        // Серверный тик
        int age = getAgeTicks() + 1;
        this.entityData.set(AGE_TICKS, age);
        ServerLevel sl = (ServerLevel) this.level();
        Vec3 launch = getLaunchPos();

        if (age == 3) {
            sl.playSound(null, launch.x, launch.y, launch.z,
                    ModSounds.RAMP_OPEN.get(), SoundSource.AMBIENT, 3.0F, 0.45F);
            for (ServerPlayer sp : sl.players()) {
                sp.playNotifySound(ModSounds.RAMP_OPEN.get(), SoundSource.AMBIENT, 0.95F, 0.45F);
            }
        }
        if (age == 8 || age == 20 || age == 32) {
            for (ServerPlayer sp : sl.players()) {
                sp.playNotifySound(ModSounds.RED_BEEP.get(), SoundSource.AMBIENT, 0.75F, 0.68F);
            }
        }

        if (age <= SILO_OPEN_TICKS) {
            Vec3 pos = samplePosition(age);
            this.setPos(pos.x, pos.y, pos.z);

            // Пар и густой дым зажигания вырываются из открывающейся шахты бункера!
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, launch.x, launch.y + 1.5, launch.z, 6, 1.8, 0.7, 1.8, 0.04);
            sl.sendParticles(ParticleTypes.CLOUD, launch.x, launch.y + 1.2, launch.z, 5, 2.0, 0.5, 2.0, 0.05);
            if (age >= 22) {
                sl.sendParticles(ParticleTypes.FLAME, launch.x, launch.y + 1.2, launch.z, 12, 1.5, 0.6, 1.5, 0.08);
            }
            if (age == SILO_OPEN_TICKS) {
                sl.playSound(null, launch.x, launch.y, launch.z,
                        ModSounds.MISSILE_LAUNCH.get(), SoundSource.AMBIENT, 4.0F, 0.95F);
                for (ServerPlayer sp : sl.players()) {
                    sp.playNotifySound(ModSounds.MISSILE_LAUNCH.get(), SoundSource.AMBIENT, 1.15F, 0.96F);
                }
            }
        } else if (age <= IMPACT_TICK) {
            Vec3 pos = samplePosition(age);
            Vec3 vel = sampleVelocity(age);
            this.setPos(pos.x, pos.y, pos.z);

            double horiz = Math.hypot(vel.x, vel.z);
            this.setYRot((float) Math.toDegrees(Math.atan2(-vel.x, vel.z)));
            this.setXRot((float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz))));

            // Огненный факел и шлейф двигателя ракеты
            sl.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 9, 0.45, 0.45, 0.45, 0.06);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, 6, 0.55, 0.55, 0.55, 0.02);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 4, 0.45, 0.45, 0.45, 0.04);

            // Пока ракета вырывается из бункера — из шахты валит дым от реактивной струи
            if (age < SILO_OPEN_TICKS + 24) {
                sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, launch.x, launch.y + 1.8, launch.z, 7, 2.6, 0.8, 2.6, 0.06);
                sl.sendParticles(ParticleTypes.FLAME, launch.x, launch.y + 1.4, launch.z, 8, 1.8, 0.5, 1.8, 0.07);
            }

            if (age % 12 == 0) {
                sl.playSound(null, pos.x, pos.y, pos.z,
                        ModSounds.MISSILE_LAUNCH.get(), SoundSource.AMBIENT, 2.2F, 0.72F);
            }
        } else if (!isExploded()) {
            // ВЗРЫВ РОВНО В НАСТРОЕННОМ ЦЕНТРЕ ГАЗОВОЙ ЗОНЫ (БЕЗ РАЗРУШЕНИЯ БЛОКОВ!)
            this.entityData.set(EXPLODED, true);
            Vec3 imp = getImpactPos();
            this.setPos(imp.x, imp.y, imp.z);

            sl.playSound(null, imp.x, imp.y, imp.z,
                    ModSounds.MISSILE_EXPLODE.get(), SoundSource.AMBIENT, 6.0F, 1.0F);
            for (ServerPlayer sp : sl.players()) {
                sp.playNotifySound(ModSounds.MISSILE_EXPLODE.get(), SoundSource.AMBIENT, 1.45F, 1.0F);
            }
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, imp.x, imp.y + 3.0, imp.z, 12, 4.5, 3.2, 4.5, 0.0);
            sl.sendParticles(ParticleTypes.FLASH, imp.x, imp.y + 5.5, imp.z, 4, 1.2, 1.2, 1.2, 0.0);

            for (int i = 0; i < 110; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                double r = 2.0 + this.random.nextDouble() * 22.0;
                double h = this.random.nextDouble() * 20.0;
                sl.sendParticles(i % 3 == 0 ? TOXIC_YELLOW : TOXIC_GREEN,
                        imp.x + Math.cos(a) * r, imp.y + h, imp.z + Math.sin(a) * r,
                        1, 0.9, 0.9, 0.9, 0.02);
            }

            if (triggerZoneOnImpact) {
                GasZoneManager.startConfiguredZone(sl, imp.x, imp.z);
            }
        } else {
            Vec3 imp = getImpactPos();
            int post = age - IMPACT_TICK;
            double ringR = 6.0 + post * 1.6;
            for (int i = 0; i < 26; i++) {
                double a = (2.0 * Math.PI * i / 26.0) + post * 0.08;
                double gx = imp.x + Math.cos(a) * ringR;
                double gz = imp.z + Math.sin(a) * ringR;
                double gy = imp.y + 1.5 + (i % 4) * 2.5;
                sl.sendParticles(i % 2 == 0 ? TOXIC_GREEN : TOXIC_YELLOW, gx, gy, gz, 2, 1.3, 1.1, 1.3, 0.01);
            }
            if (post % 8 == 0) {
                sl.playSound(null, imp.x, imp.y, imp.z,
                        ModSounds.GAS_HISS.get(), SoundSource.AMBIENT, 2.2F, 0.6F);
            }
            if (age >= TOTAL_TICKS) {
                this.discard();
            }
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSq) { return distanceSq < 900.0 * 900.0; }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
