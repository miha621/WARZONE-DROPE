package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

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
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropHelper.playCutsceneSound(soundId, volume, pitch));
        ctx.get().setPacketHandled(true);
    }
}
