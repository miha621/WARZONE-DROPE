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
 * Оптимизированная 3D баллистическая газовая ракета (v2.6.0):
 * - Никакого спама тысячами сетевых пакетов частиц!
 * - Все шлейфы огня, пара в шахте и клубы газа спавнятся локально и экономно на клиенте,
 *   а сам взрыв рисуется быстрой 3D ударной волной на GPU (стабильно высокий FPS!).
 */
public class GasMissileEntity extends Entity {
    public static final int SILO_OPEN_TICKS = 36;
    public static final int IMPACT_TICK = 130;
    public static final int TOTAL_TICKS = 175;

    // Уменьшенный оптимальный размер частиц пыли для быстрого GPU fill-rate
    public static final DustParticleOptions TOXIC_GREEN =
            new DustParticleOptions(new Vector3f(0.18F, 0.94F, 0.28F), 2.1F);
    public static final DustParticleOptions TOXIC_YELLOW =
            new DustParticleOptions(new Vector3f(0.62F, 0.96F, 0.18F), 1.8F);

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
    private boolean clientExplosionBurstSpawned = false;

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

    public float getDoorOpenProgress(float smoothAge) {
        float u = Mth.clamp((smoothAge - 2.0F) / 26.0F, 0.0F, 1.0F);
        return u * u * (3.0F - 2.0F * u);
    }

    public Vec3 samplePosition(float smoothAge) {
        Vec3 launch = getLaunchPos();
        Vec3 impact = getImpactPos();

        if (smoothAge <= SILO_OPEN_TICKS) {
            float prep = Mth.clamp((smoothAge - 22.0F) / 14.0F, 0.0F, 1.0F);
            float lift = prep * prep * 2.5F;
            return new Vec3(launch.x, launch.y - 6.8 + lift, launch.z);
        }

        float u = Mth.clamp((smoothAge - SILO_OPEN_TICKS) / (float) (IMPACT_TICK - SILO_OPEN_TICKS), 0.0F, 1.0F);
        float s = u * u * (2.25F - 1.25F * u);
        float inv = 1.0F - s;

        double p0x = launch.x, p0y = launch.y - 4.3, p0z = launch.z;
        double p1x = launch.x, p1y = launch.y + 92.0, p1z = launch.z;
        double p2x = Mth.lerp(0.76, launch.x, impact.x);
        double p2y = Math.max(launch.y, impact.y) + 128.0;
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
        if (smoothAge <= SILO_OPEN_TICKS + 1.0F) return new Vec3(0.0, 1.0, 0.0);
        Vec3 p0 = samplePosition(Math.max(SILO_OPEN_TICKS, smoothAge - 0.5F));
        Vec3 p1 = samplePosition(Math.min(IMPACT_TICK, smoothAge + 0.5F));
        Vec3 v = p1.subtract(p0);
        return v.lengthSqr() > 0.00001 ? v : new Vec3(0.0, 1.0, 0.0);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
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
            tickClient();
            return;
        }

        // Серверный тик: только логика, звуки и запуск зоны — НОЛЬ спама частиц по сети!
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
        } else if (!isExploded()) {
            this.entityData.set(EXPLODED, true);
            Vec3 imp = getImpactPos();
            this.setPos(imp.x, imp.y, imp.z);

            sl.playSound(null, imp.x, imp.y, imp.z,
                    ModSounds.MISSILE_EXPLODE.get(), SoundSource.AMBIENT, 6.0F, 1.0F);
            for (ServerPlayer sp : sl.players()) {
                sp.playNotifySound(ModSounds.MISSILE_EXPLODE.get(), SoundSource.AMBIENT, 1.45F, 1.0F);
            }
            if (triggerZoneOnImpact) {
                GasZoneManager.startConfiguredZone(sl, imp.x, imp.z);
            }
        } else {
            if (age >= TOTAL_TICKS) {
                this.discard();
            }
        }
    }

    /**
     * Лёгкие, короткоживущие локальные клиентские частицы (без тяжёлого кострового дыма и лагов!).
     */
    private void tickClient() {
        int syncedAge = getAgeTicks();
        if (Math.abs(clientAgeSmooth - syncedAge) > 4.0F) {
            clientAgeSmooth = syncedAge;
        } else {
            clientAgeSmooth = Mth.lerp(0.5F, clientAgeSmooth + 1.0F, syncedAge);
        }

        Level lvl = this.level();
        Vec3 launch = getLaunchPos();

        if (!isExploded()) {
            Vec3 pos = samplePosition(clientAgeSmooth);
            Vec3 vel = sampleVelocity(clientAgeSmooth);
            this.setPosRaw(pos.x, pos.y, pos.z);
            double horiz = Math.hypot(vel.x, vel.z);
            this.setYRot((float) Math.toDegrees(Math.atan2(-vel.x, vel.z)));
            this.setXRot((float) -Math.toDegrees(Math.atan2(vel.y, Math.max(0.001, horiz))));

            if (clientAgeSmooth <= SILO_OPEN_TICKS) {
                if (this.tickCount % 2 == 0) {
                    lvl.addParticle(ParticleTypes.CLOUD,
                            launch.x + (random.nextDouble() - 0.5) * 2.4,
                            launch.y + 1.4,
                            launch.z + (random.nextDouble() - 0.5) * 2.4,
                            0.0, 0.10, 0.0);
                    if (clientAgeSmooth >= 22.0F) {
                        lvl.addParticle(ParticleTypes.FLAME,
                                launch.x + (random.nextDouble() - 0.5) * 1.8,
                                launch.y + 1.2,
                                launch.z + (random.nextDouble() - 0.5) * 1.8,
                                0.0, 0.14, 0.0);
                    }
                }
            } else {
                // Компактный чёткий шлейф ракеты: 2 огня + 1 облачко каждые 2 тика
                lvl.addParticle(ParticleTypes.FLAME,
                        pos.x + (random.nextDouble() - 0.5) * 0.4,
                        pos.y + (random.nextDouble() - 0.5) * 0.4,
                        pos.z + (random.nextDouble() - 0.5) * 0.4,
                        0.0, -0.04, 0.0);
                if (this.tickCount % 2 == 0) {
                    lvl.addParticle(ParticleTypes.POOF, pos.x, pos.y, pos.z, 0.0, 0.02, 0.0);
                }
            }
        } else {
            Vec3 imp = getImpactPos();
            if (!clientExplosionBurstSpawned) {
                clientExplosionBurstSpawned = true;
                lvl.addParticle(ParticleTypes.EXPLOSION_EMITTER, imp.x, imp.y + 2.5, imp.z, 0.0, 0.0, 0.0);
                lvl.addParticle(ParticleTypes.FLASH, imp.x, imp.y + 4.0, imp.z, 0.0, 0.0, 0.0);
                for (int i = 0; i < 20; i++) {
                    double a = (Math.PI * 2.0 * i) / 20.0;
                    double r = 3.0 + random.nextDouble() * 12.0;
                    lvl.addParticle(i % 2 == 0 ? TOXIC_GREEN : TOXIC_YELLOW,
                            imp.x + Math.cos(a) * r, imp.y + 2.0 + random.nextDouble() * 10.0, imp.z + Math.sin(a) * r,
                            Math.cos(a) * 0.12, 0.08, Math.sin(a) * 0.12);
                }
            } else if (this.tickCount % 3 == 0) {
                int post = Math.max(1, getAgeTicks() - IMPACT_TICK);
                double ringR = 7.0 + post * 1.5;
                for (int i = 0; i < 6; i++) {
                    double a = (Math.PI * 2.0 * i / 6.0) + post * 0.15;
                    lvl.addParticle(i % 2 == 0 ? TOXIC_GREEN : TOXIC_YELLOW,
                            imp.x + Math.cos(a) * ringR, imp.y + 2.0 + (i % 3) * 2.5, imp.z + Math.sin(a) * ringR,
                            0.0, 0.04, 0.0);
                }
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
