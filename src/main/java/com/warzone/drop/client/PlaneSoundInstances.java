package com.warzone.drop.client;

import com.warzone.drop.entity.DropPlaneEntity;
import com.warzone.drop.entity.ExtractionHeliEntity;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * Непрерывные зацикленные звуки самолёта C-130 (как в Warzone):
 * 1. EngineRoarSound — мощный 3D рёв 4 турбовинтовых двигателей с плавным нарастанием на взлёте
 *    и затуханием с расстоянием (слышно издалека при пролёте над картой!).
 * 2. CabinHumSound — глубокий вибрирующий гул внутри грузового отсека, когда игрок на борту.
 */
public class PlaneSoundInstances {

    public static class EngineRoarSound extends AbstractTickableSoundInstance {
        private final DropPlaneEntity plane;

        public EngineRoarSound(DropPlaneEntity plane) {
            super(ModSounds.ENGINE_ROAR.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.plane = plane;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.05F;
            this.pitch = 0.85F;
            this.attenuation = Attenuation.NONE; // Ручной плавный расчёт дальности до 220 блоков
            this.x = plane.getX();
            this.y = plane.getY();
            this.z = plane.getZ();
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (plane.isRemoved() || !plane.isAlive() || mc.player == null) {
                this.stop();
                return;
            }
            this.x = plane.getX();
            this.y = plane.getY();
            this.z = plane.getZ();

            int phase = plane.getPhase();
            boolean riding = mc.player.getVehicle() == plane;
            double dist = mc.player.position().distanceTo(plane.position());

            float distAtten = riding ? 1.0F : (float) Mth.clamp(1.0 - (dist / 240.0), 0.0, 1.0);
            distAtten = distAtten * distAtten;

            float targetVol;
            float targetPitch;

            if (phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
                targetVol = 0.05F;
                targetPitch = 0.85F;
            } else if (phase == DropPlaneEntity.PHASE_BOARDING) {
                targetVol = 0.55F * distAtten;
                targetPitch = 0.72F;
            } else if (phase == DropPlaneEntity.PHASE_TAKEOFF) {
                float t = Mth.clamp(plane.getPhaseTicks() / (float) DropPlaneEntity.TAKEOFF_DURATION, 0.0F, 1.0F);
                targetVol = Mth.lerp(t, 0.65F, 1.35F) * distAtten;
                targetPitch = Mth.lerp(t, 0.75F, 1.15F);
            } else if (phase == DropPlaneEntity.PHASE_APPROACH) {
                targetVol = 1.25F * distAtten;
                targetPitch = 1.05F;
            } else if (phase == DropPlaneEntity.PHASE_CARGO_BAY_INTRO || phase == DropPlaneEntity.PHASE_DROP_OPEN) {
                // Внутри отсека приглушаем внешние винты (их дополняет глубокий гул фюзеляжа), а при открытой рампе громче!
                float rampBoost = 0.72F + plane.getRampOpen() * 0.45F;
                targetVol = (riding ? rampBoost : 1.15F) * distAtten;
                targetPitch = 0.98F;
            } else {
                targetVol = 0.95F * distAtten;
                targetPitch = 0.92F;
            }

            this.volume = Mth.lerp(0.15F, this.volume, Math.max(0.01F, targetVol));
            this.pitch = Mth.lerp(0.12F, this.pitch, targetPitch);
        }
    }

    public static class CabinHumSound extends AbstractTickableSoundInstance {
        private final DropPlaneEntity plane;

        public CabinHumSound(DropPlaneEntity plane) {
            super(ModSounds.CABIN_HUM.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.plane = plane;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.05F;
            this.pitch = 0.95F;
            this.attenuation = Attenuation.NONE;
            this.relative = true;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (plane.isRemoved() || !plane.isAlive() || mc.player == null || mc.player.getVehicle() != plane) {
                this.stop();
                return;
            }

            int phase = plane.getPhase();
            float targetVol;
            float targetPitch;
            if (phase == DropPlaneEntity.PHASE_MISSILE_CUTSCENE) {
                targetVol = 0.01F;
                targetPitch = 0.85F;
            } else if (phase == DropPlaneEntity.PHASE_BOARDING) {
                targetVol = 0.45F;
                targetPitch = 0.78F;
            } else if (phase == DropPlaneEntity.PHASE_TAKEOFF) {
                float t = Mth.clamp(plane.getPhaseTicks() / (float) DropPlaneEntity.TAKEOFF_DURATION, 0.0F, 1.0F);
                targetVol = Mth.lerp(t, 0.50F, 1.05F);
                targetPitch = Mth.lerp(t, 0.80F, 1.10F);
            } else {
                targetVol = 0.90F + plane.getRampOpen() * 0.25F;
                targetPitch = 0.96F + plane.getRampOpen() * 0.08F;
            }

            this.volume = Mth.lerp(0.15F, this.volume, targetVol);
            this.pitch = Mth.lerp(0.12F, this.pitch, targetPitch);
        }
    }

    public static class HeliRotorSound extends AbstractTickableSoundInstance {
        private final ExtractionHeliEntity heli;

        public HeliRotorSound(ExtractionHeliEntity heli) {
            super(ModSounds.HELI_ROTOR.get(), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.heli = heli;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.08F;
            this.pitch = 1.0F;
            this.attenuation = Attenuation.NONE;
        }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (heli.isRemoved() || !heli.isAlive() || mc.player == null) {
                this.stop();
                return;
            }
            double dist = mc.player.position().distanceTo(heli.position());
            float atten = (float) Mth.clamp(1.0 - dist / 160.0, 0.15, 1.0);
            float targetVol = 1.15F * atten;
            float targetPitch = heli.getPhase() == ExtractionHeliEntity.PHASE_DEPARTURE ? 1.08F : 0.98F;
            this.volume = Mth.lerp(0.15F, this.volume, targetVol);
            this.pitch = Mth.lerp(0.12F, this.pitch, targetPitch);
        }
    }
}
