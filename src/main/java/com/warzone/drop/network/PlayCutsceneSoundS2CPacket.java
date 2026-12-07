package com.warzone.drop.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Проигрывает кинематографический звук на клиенте БЕЗ затухания по дистанции (Attenuation.NONE)!
 * Решает проблему, когда во время кат-сцены камера (cameraDummy) находится у бункера/ракеты,
 * а тело игрока на борту C-130 за 300 блоков — звук взлёта и взрыва ракеты теперь ВСЕГДА слышен чётко и громко!
 */
public class PlayCutsceneSoundS2CPacket {
    private final ResourceLocation soundId;
    private final float volume;
    private final float pitch;

    public PlayCutsceneSoundS2CPacket(SoundEvent sound, float volume, float pitch) {
        this(sound.getLocation(), volume, pitch);
    }

    public PlayCutsceneSoundS2CPacket(ResourceLocation soundId, float volume, float pitch) {
        this.soundId = soundId;
        this.volume = volume;
        this.pitch = pitch;
    }

    public PlayCutsceneSoundS2CPacket(FriendlyByteBuf buf) {
        this.soundId = buf.readResourceLocation();
        this.volume = buf.readFloat();
        this.pitch = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeResourceLocation(soundId);
        buf.writeFloat(volume);
        buf.writeFloat(pitch);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getSoundManager() != null) {
                mc.getSoundManager().play(new SimpleSoundInstance(
                        soundId,
                        SoundSource.MASTER,
                        volume,
                        pitch,
                        SoundInstance.createUnseededRandom(),
                        false,
                        0,
                        SoundInstance.Attenuation.NONE,
                        0.0D, 0.0D, 0.0D,
                        true
                ));
            }
        });
    }
}
