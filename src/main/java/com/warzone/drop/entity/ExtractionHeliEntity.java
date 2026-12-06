package com.warzone.drop.entity;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.data.TeamManager;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 3D Вертолёт эвакуации победителя/команды (Warzone Victory Extraction):
 * - PHASE_APPROACH (0..85 тиков): вертолёт прилетает сверху издалека с наклоном носа и плавно зависает над победителем.
 * - PHASE_ROPE_PICKUP (85..170 тиков): сбрасывает тактический трос, поднимает победителей по тросу прямо в кабину!
 * - PHASE_DEPARTURE (170..265 тиков): вертолёт с победителями на борту набирает высоту и улетает в облака под фанфары!
 */
public class ExtractionHeliEntity extends Entity {
    public static final int PHASE_APPROACH = 0;
    public static final int PHASE_ROPE_PICKUP = 1;
    public static final int PHASE_DEPARTURE = 2;

    public static final int APPROACH_TICKS = 85;
    public static final int PICKUP_TICKS = 85;
    public static final int DEPARTURE_TICKS = 95;

    private static final EntityDataAccessor<Float> HOVER_X = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HOVER_Y = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HOVER_Z = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_TICKS = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ROPE_EXTEND = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HOIST_PROGRESS = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH_DEG = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> WINNER_LABEL = SynchedEntityData.defineId(ExtractionHeliEntity.class, EntityDataSerializers.STRING);

    public float prevRopeExtend = 0.0F, smoothRopeExtend = 0.0F;
    public float prevPitchDeg = 0.0F, smoothPitchDeg = 0.0F;
    public float clientPhaseTicks = 0.0F;
    private int lastClientPhase = -1;

    private final List<UUID> winnerUuids = new ArrayList<>();
    private Vec3 groundReturnPos = Vec3.ZERO;

    public ExtractionHeliEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public void configure(Vec3 groundPos, float yaw, List<ServerPlayer> winners, String winnerLabel) {
        this.groundReturnPos = groundPos;
        double hoverY = groundPos.y + 11.5;
        this.entityData.set(HOVER_X, (float) groundPos.x);
        this.entityData.set(HOVER_Y, (float) hoverY);
        this.entityData.set(HOVER_Z, (float) groundPos.z);
        this.entityData.set(PHASE, PHASE_APPROACH);
        this.entityData.set(PHASE_TICKS, 0);
        this.entityData.set(ROPE_EXTEND, 0.0F);
        this.entityData.set(HOIST_PROGRESS, 0.0F);
        this.entityData.set(PITCH_DEG, 14.0F);
        this.entityData.set(WINNER_LABEL, winnerLabel);

        this.winnerUuids.clear();
        for (ServerPlayer sp : winners) {
            this.winnerUuids.add(sp.getUUID());
        }

        Vec3 startPos = sampleApproachPos(0.0F, yaw);
        this.setPos(startPos.x, startPos.y, startPos.z);
        this.xo = startPos.x;
        this.yo = startPos.y;
        this.zo = startPos.z;
        this.setYRot(yaw);
        this.yRotO = yaw;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HOVER_X, 0.0F);
        this.entityData.define(HOVER_Y, 90.0F);
        this.entityData.define(HOVER_Z, 0.0F);
        this.entityData.define(PHASE, PHASE_APPROACH);
        this.entityData.define(PHASE_TICKS, 0);
        this.entityData.define(ROPE_EXTEND, 0.0F);
        this.entityData.define(HOIST_PROGRESS, 0.0F);
        this.entityData.define(PITCH_DEG, 0.0F);
        this.entityData.define(WINNER_LABEL, "ПОБЕДИТЕЛЬ");
    }

    public Vec3 getHoverPos() { return new Vec3(entityData.get(HOVER_X), entityData.get(HOVER_Y), entityData.get(HOVER_Z)); }
    public int getPhase() { return entityData.get(PHASE); }
    public int getPhaseTicks() { return entityData.get(PHASE_TICKS); }
    public float getRopeExtend() { return entityData.get(ROPE_EXTEND); }
    public float getHoistProgress() { return entityData.get(HOIST_PROGRESS); }
    public float getPitchDeg() { return entityData.get(PITCH_DEG); }
    public String getWinnerLabel() { return entityData.get(WINNER_LABEL); }

    public Vec3 sampleApproachPos(float t, float yawDeg) {
        float s = Mth.clamp(t, 0.0F, 1.0F);
        float ease = 1.0F - (1.0F - s) * (1.0F - s) * (1.0F - s); // Плавное торможение на подлёте!
        Vec3 hover = getHoverPos();
        double rad = Math.toRadians(yawDeg);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        double distBack = (1.0F - ease) * 78.0;
        double extraY = (1.0F - ease) * 34.0;
        return new Vec3(hover.x - fwdX * distBack, hover.y + extraY, hover.z - fwdZ * distBack);
    }

    public Vec3 sampleDeparturePos(float t, float yawDeg) {
        float s = Mth.clamp(t, 0.0F, 1.0F);
        float ease = s * s * (2.2F - 1.2F * s);
        Vec3 hover = getHoverPos();
        double rad = Math.toRadians(yawDeg);
        double fwdX = -Math.sin(rad);
        double fwdZ = Math.cos(rad);
        return new Vec3(hover.x + fwdX * (ease * 95.0), hover.y + ease * 46.0, hover.z + fwdZ * (ease * 95.0));
    }

    public Vec3 localToWorld(double localRight, double localUp, double localForward) {
        return DropPlaneEntity.localToWorldAt(this.position(), this.getYRot(), localRight, localUp, localForward);
    }

    /**
     * Точный перевод локальных координат 3D-модели вертолёта (mx, my, mz) в мировые координаты
     * с учётом тангажа (Axis.XP(pitch)) и курса (Axis.YP(-yaw)) — 100% совпадение с ExtractionHeliRenderer!
     */
    public Vec3 modelLocalToWorldPitched(double mx, double my, double mz, float pitchDeg) {
        double pRad = Math.toRadians(pitchDeg);
        double y1 = my * Math.cos(pRad) - mz * Math.sin(pRad);
        double z1 = my * Math.sin(pRad) + mz * Math.cos(pRad);

        double yawRad = Math.toRadians(this.getYRot());
        double cosY = Math.cos(yawRad);
        double sinY = Math.sin(yawRad);
        // Axis.YP(-yaw): Xw = x*cos(yaw) - z*sin(yaw), Zw = x*sin(yaw) + z*cos(yaw)
        double wx = this.getX() + mx * cosY - z1 * sinY;
        double wy = this.getY() + y1;
        double wz = this.getZ() + mx * sinY + z1 * cosY;
        return new Vec3(wx, wy, wz);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.position().distanceToSqr(x, y, z) > 40.0 * 40.0) {
            this.setPos(x, y, z);
            this.xo = x; this.yo = y; this.zo = z;
            this.setYRot(yRot); this.yRotO = yRot;
        }
    }

    @Override
    public void tick() {
        super.tick();
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();
        this.yRotO = this.getYRot();

        this.prevRopeExtend = this.smoothRopeExtend;
        this.smoothRopeExtend = Mth.lerp(0.28F, this.smoothRopeExtend, getRopeExtend());
        this.prevPitchDeg = this.smoothPitchDeg;
        this.smoothPitchDeg = Mth.lerp(0.20F, this.smoothPitchDeg, getPitchDeg());

        int phase = getPhase();
        int syncedTicks = getPhaseTicks();
        if (this.level().isClientSide) {
            if (phase != lastClientPhase) {
                lastClientPhase = phase;
                clientPhaseTicks = syncedTicks;
            } else {
                clientPhaseTicks += 1.0F;
                float drift = syncedTicks - clientPhaseTicks;
                if (Math.abs(drift) > 4.0F) clientPhaseTicks += drift * 0.25F;
            }
        }
        float pTicks = this.level().isClientSide ? clientPhaseTicks : syncedTicks;

        if (phase == PHASE_APPROACH) {
            float t = Mth.clamp(pTicks / (float) APPROACH_TICKS, 0.0F, 1.0F);
            Vec3 pos = sampleApproachPos(t, this.getYRot());
            this.setPos(pos.x, pos.y, pos.z);
        } else if (phase == PHASE_ROPE_PICKUP) {
            Vec3 hover = getHoverPos();
            double bob = Math.sin(this.tickCount * 0.12) * 0.22;
            this.setPos(hover.x, hover.y + bob, hover.z);
        } else {
            float t = Mth.clamp(pTicks / (float) DEPARTURE_TICKS, 0.0F, 1.0F);
            Vec3 pos = sampleDeparturePos(t, this.getYRot());
            this.setPos(pos.x, pos.y, pos.z);
        }

        if (this.level().isClientSide) {
            if (phase == PHASE_ROPE_PICKUP && this.tickCount % 3 == 0) {
                Vec3 h = getHoverPos();
                for (int i = 0; i < 2; i++) {
                    double a = this.random.nextDouble() * Math.PI * 2.0;
                    double r = 2.0 + this.random.nextDouble() * 4.0;
                    this.level().addParticle(ParticleTypes.CLOUD,
                            h.x + Math.cos(a) * r, h.y - 10.5, h.z + Math.sin(a) * r,
                            Math.cos(a) * 0.14, 0.03, Math.sin(a) * 0.14);
                }
            }
        } else {
            tickServer((ServerLevel) this.level(), phase);
        }
    }

    private void tickServer(ServerLevel sl, int phase) {
        int pTicks = getPhaseTicks() + 1;
        this.entityData.set(PHASE_TICKS, pTicks);



        if (phase == PHASE_APPROACH) {
            if (pTicks == 1) {
                for (ServerPlayer sp : sl.players()) {
                    sp.playNotifySound(ModSounds.VICTORY_FANFARE.get(), SoundSource.AMBIENT, 1.0F, 1.0F);
                    sp.displayClientMessage(Component.literal("§6§l[ПОБЕДА!] §a" + getWinnerLabel() + " §f— вертолёт эвакуации прибывает!"), false);
                }
            }
            float t = Mth.clamp(pTicks / (float) APPROACH_TICKS, 0.0F, 1.0F);
            // Торможение (flare): сначала наклон вперёд, затем лёгкий крен назад, затем ровно!
            float pitch = t < 0.65F ? Mth.lerp(t / 0.65F, 16.0F, -8.0F) : Mth.lerp((t - 0.65F) / 0.35F, -8.0F, 0.0F);
            this.entityData.set(PITCH_DEG, pitch);

            if (pTicks >= APPROACH_TICKS) {
                this.entityData.set(PHASE, PHASE_ROPE_PICKUP);
                this.entityData.set(PHASE_TICKS, 0);
                this.entityData.set(PITCH_DEG, 0.0F);
            }
        } else if (phase == PHASE_ROPE_PICKUP) {
            // 0..25 тиков: сбрасываем трос вниз до земли; 25..75 тиков: поднимаем победителей по тросу в кабину!
            if (pTicks <= 25) {
                float u = Mth.clamp(pTicks / 25.0F, 0.0F, 1.0F);
                this.entityData.set(ROPE_EXTEND, u * u * (3.0F - 2.0F * u));
            } else {
                this.entityData.set(ROPE_EXTEND, 1.0F);
                if (pTicks == 26) {
                    // Подцепляем всех живых победителей на эвакуационный трос
                    for (UUID uid : winnerUuids) {
                        ServerPlayer sp = sl.getServer().getPlayerList().getPlayer(uid);
                        if (sp != null && sp.level() == sl && sp.isAlive()) {
                            sp.fallDistance = 0.0F;
                            sp.startRiding(this, true);
                        }
                    }
                    sl.playSound(null, this.getX(), this.getY(), this.getZ(),
                            ModSounds.CHUTE_OPEN.get(), SoundSource.PLAYERS, 1.2F, 1.1F);
                }
                float hoist = Mth.clamp((pTicks - 26) / 48.0F, 0.0F, 1.0F);
                this.entityData.set(HOIST_PROGRESS, hoist * hoist * (3.0F - 2.0F * hoist));
            }

            if (pTicks >= PICKUP_TICKS) {
                this.entityData.set(HOIST_PROGRESS, 1.0F);
                this.entityData.set(ROPE_EXTEND, 0.0F);
                this.entityData.set(PHASE, PHASE_DEPARTURE);
                this.entityData.set(PHASE_TICKS, 0);
                for (ServerPlayer sp : sl.players()) {
                    sp.playNotifySound(ModSounds.VICTORY_FANFARE.get(), SoundSource.AMBIENT, 1.1F, 1.05F);
                }
            }
        } else {
            float t = Mth.clamp(pTicks / (float) DEPARTURE_TICKS, 0.0F, 1.0F);
            this.entityData.set(PITCH_DEG, Mth.clamp(t * 2.5F, 0.0F, 1.0F) * 14.0F);

            if (pTicks >= DEPARTURE_TICKS) {
                // Завершаем матч, безопасно возвращаем победителей на землю и отключаем зону!
                List<Entity> riders = new ArrayList<>(this.getPassengers());
                for (Entity e : riders) {
                    e.stopRiding();
                    if (e instanceof ServerPlayer sp) {
                        sp.fallDistance = 0.0F;
                        sp.teleportTo(sl, groundReturnPos.x, groundReturnPos.y + 0.5, groundReturnPos.z, sp.getYRot(), 0.0F);
                        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 3, false, false, false));
                        sp.displayClientMessage(Component.literal("§6§l[МАТЧ ЗАВЕРШЁН] §aЭвакуация прошла успешно!"), true);
                    }
                }
                GasZoneManager.stopZone(sl);
                TeamManager.endMatch(sl);
                this.discard();
            }
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) { return this.getPassengers().size() < 8; }
    @Override
    public boolean shouldRiderSit() {
        return getPhase() == PHASE_DEPARTURE || getHoistProgress() >= 0.92F;
    }

    @Override
    public boolean dismountsUnderwater() { return false; }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction callback) {
        if (!this.hasPassenger(passenger)) return;
        int idx = Math.max(0, this.getPassengers().indexOf(passenger));
        float hoist = getHoistProgress();
        float curPitch = this.level().isClientSide ? this.smoothPitchDeg : this.getPitchDeg();

        if (getPhase() == PHASE_ROPE_PICKUP && hoist < 0.92F) {
            // Победители плавно поднимаются по тросу с земли прямо в открытую кабину
            double yOff = Mth.lerp(hoist / 0.92F, -10.2, 0.10) - idx * 0.85;
            Vec3 p = modelLocalToWorldPitched(0.0, yOff, -0.40, curPitch);
            callback.accept(passenger, p.x, p.y, p.z);
        } else {
            // ТОЧНАЯ ПОСАДКА В 3D ТАКТИЧЕСКИЕ КРЕСЛА (верх подушки y = 0.50F -> ноги/таз сидящего ровно на подушке!)
            // В Minecraft HumanoidModel низ таза сидящего игрока находится на +0.587 блока выше entity.getY(),
            // поэтому вычитаем 0.59 от мировой высоты подушки кресла -> НОЛЬ левитации даже при наклоне вертолёта!
            boolean rightDoorSide = (idx % 2 == 0); // Правая дверь модели (-X), Левая дверь модели (+X)
            int row = (idx / 2) % 2;
            double seatX = rightDoorSide ? -0.84 : 0.84;
            double seatZ = (row == 0) ? 0.55 : -0.85;
            double seatTopY = 0.50;

            Vec3 seatSurface = modelLocalToWorldPitched(seatX, seatTopY, seatZ, curPitch);
            callback.accept(passenger, seatSurface.x, seatSurface.y - 0.59, seatSurface.z);

            // Поворачиваем сидящего игрока лицом к открытому дверному проёму (как в Warzone!)
            float seatFaceYaw = Mth.wrapDegrees(this.getYRot() + (rightDoorSide ? 90.0F : -90.0F));
            passenger.setYRot(seatFaceYaw);
            passenger.setYHeadRot(seatFaceYaw);
            passenger.yRotO = seatFaceYaw;
            if (passenger instanceof LivingEntity living) {
                living.yBodyRot = seatFaceYaw;
                living.yBodyRotO = seatFaceYaw;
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
