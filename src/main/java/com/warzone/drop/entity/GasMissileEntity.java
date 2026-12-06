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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3f;

/**
 * 3D баллистическая газовая ракета с идеально плавной траекторией на клиенте и сервере:
 * клиент локально просчитывает кривую с точностью до кадра (partialTick) без сетевых рывков!
 */
public class GasMissileEntity extends Entity {
    public static final int FLIGHT_TICKS = 100;
    public static final int TOTAL_TICKS = 145;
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

    public Vec3 sampleArc(float t) {
        // Плавный медленный разгон при старте со стартовой площадки и ускорение при пикировании!
        float s = Mth.clamp(t, 0.0F, 1.0F);
        float eased = s * s * (2.4F - 1.4F * s);
        Vec3 a = getLaunchPos();
        Vec3 b = getImpactPos();
        double x = Mth.lerp(eased, a.x, b.x);
        double z = Mth.lerp(eased, a.z, b.z);
        double baseY = Mth.lerp(eased, a.y, b.y);
        double arc = 4.0 * eased * (1.0 - eased) * 118.0;
        return new Vec3(x, baseY + arc, z);
    }

    public Vec3 sampleVelocity(float t) {
        Vec3 p0 = sampleArc(Math.max(0.0F, t - 0.012F));
        Vec3 p1 = sampleArc(Math.min(1.0F, t + 0.012F));
        return p1.subtract(p0);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        // Клиент сам идеально плавно вычисляет позицию ракеты по sampleArc(), игнорируем рваный lerpTo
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
                float t = Mth.clamp(clientAgeSmooth / (float) FLIGHT_TICKS, 0.0F, 1.0F);
                Vec3 pos = sampleArc(t);
                Vec3 vel = sampleVelocity(t);
                this.setPosRaw(pos.x, pos.y, pos.z);
                if (vel.lengthSqr() > 0.0001) {
                    double horiz = Math.hypot(vel.x, vel.z);
                    this.setYRot((float) Math.toDegrees(Math.atan2(-vel.x, vel.z)));
                    this.setXRot((float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz))));
                }
            }
            return;
        }

        // Серверный тик
        int age = getAgeTicks() + 1;
        this.entityData.set(AGE_TICKS, age);
        ServerLevel sl = (ServerLevel) this.level();

        if (age == 1) {
            sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.MISSILE_LAUNCH.get(), SoundSource.AMBIENT, 3.2F, 0.52F);
        }

        if (age <= FLIGHT_TICKS) {
            float t = Mth.clamp(age / (float) FLIGHT_TICKS, 0.0F, 1.0F);
            Vec3 pos = sampleArc(t);
            Vec3 vel = sampleVelocity(t);
            this.setPos(pos.x, pos.y, pos.z);

            if (vel.lengthSqr() > 0.0001) {
                double horiz = Math.hypot(vel.x, vel.z);
                this.setYRot((float) Math.toDegrees(Math.atan2(-vel.x, vel.z)));
                this.setXRot((float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz))));
            }

            sl.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 8, 0.45, 0.45, 0.45, 0.06);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.x, pos.y, pos.z, 5, 0.55, 0.55, 0.55, 0.02);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, pos.y, pos.z, 4, 0.4, 0.4, 0.4, 0.04);

            if (age % 12 == 0) {
                sl.playSound(null, pos.x, pos.y, pos.z,
                        ModSounds.MISSILE_LAUNCH.get(), SoundSource.AMBIENT, 1.8F, 0.72F);
            }
        } else if (!isExploded()) {
            this.entityData.set(EXPLODED, true);
            Vec3 imp = getImpactPos();
            this.setPos(imp.x, imp.y, imp.z);

            sl.playSound(null, imp.x, imp.y, imp.z,
                    ModSounds.MISSILE_EXPLODE.get(), SoundSource.AMBIENT, 5.0F, 0.46F);
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, imp.x, imp.y + 3.0, imp.z, 10, 4.0, 3.0, 4.0, 0.0);
            sl.sendParticles(ParticleTypes.FLASH, imp.x, imp.y + 5.0, imp.z, 3, 1.0, 1.0, 1.0, 0.0);

            for (int i = 0; i < 95; i++) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                double r = 2.0 + this.random.nextDouble() * 20.0;
                double h = this.random.nextDouble() * 18.0;
                sl.sendParticles(i % 3 == 0 ? TOXIC_YELLOW : TOXIC_GREEN,
                        imp.x + Math.cos(a) * r, imp.y + h, imp.z + Math.sin(a) * r,
                        1, 0.8, 0.8, 0.8, 0.02);
            }

            if (triggerZoneOnImpact) {
                GasZoneManager.startConfiguredZone(sl, imp.x, imp.z);
            }
        } else {
            Vec3 imp = getImpactPos();
            int post = age - FLIGHT_TICKS;
            double ringR = 6.0 + post * 1.45;
            for (int i = 0; i < 24; i++) {
                double a = (2.0 * Math.PI * i / 24.0) + post * 0.08;
                double gx = imp.x + Math.cos(a) * ringR;
                double gz = imp.z + Math.sin(a) * ringR;
                double gy = imp.y + 1.5 + (i % 4) * 2.4;
                sl.sendParticles(i % 2 == 0 ? TOXIC_GREEN : TOXIC_YELLOW, gx, gy, gz, 2, 1.2, 1.0, 1.2, 0.01);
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
    public boolean shouldRenderAtSqrDistance(double distanceSq) { return distanceSq < 700.0 * 700.0; }
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
}
