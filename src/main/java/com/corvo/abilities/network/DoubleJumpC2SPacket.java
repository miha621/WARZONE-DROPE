package com.corvo.abilities.network;

import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class DoubleJumpC2SPacket {
    public DoubleJumpC2SPacket() {}

    public DoubleJumpC2SPacket(FriendlyByteBuf buf) {}

    public void toBytes(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player == null || !CorvoData.hasMark(player)) return;

        // Полный иммунитет к урону от падения после двойного прыжка до приземления
        CorvoData.grantDoubleJumpFallImmunity(player);

        ServerLevel level = player.serverLevel();
        level.sendParticles(
                ParticleTypes.CLOUD,
                player.getX(), player.getY() + 0.1, player.getZ(),
                10, 0.28, 0.05, 0.28, 0.05
        );
        level.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                ModSounds.DOUBLE_JUMP.get(),
                SoundSource.PLAYERS,
                0.6F,
                1.45F
        );
    }
}
