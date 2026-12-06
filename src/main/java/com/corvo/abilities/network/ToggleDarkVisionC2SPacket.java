package com.corvo.abilities.network;

import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.sound.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ToggleDarkVisionC2SPacket {
    private final boolean enabled;

    public ToggleDarkVisionC2SPacket(boolean enabled) {
        this.enabled = enabled;
    }

    public ToggleDarkVisionC2SPacket(FriendlyByteBuf buf) {
        this.enabled = buf.readBoolean();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.enabled);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player == null || !CorvoData.hasMark(player)) return;

        if (enabled) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.NIGHT_VISION,
                    MobEffectInstance.INFINITE_DURATION,
                    0,
                    false,
                    false,
                    false
            ));
            player.serverLevel().playSound(
                    null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.DARK_VISION_ON.get(), SoundSource.PLAYERS, 0.5F, 0.55F
            );
        } else {
            player.removeEffect(MobEffects.NIGHT_VISION);
            player.serverLevel().playSound(
                    null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.DARK_VISION_OFF.get(), SoundSource.PLAYERS, 0.5F, 0.55F
            );
        }
    }
}
