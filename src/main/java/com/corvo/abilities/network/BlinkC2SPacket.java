package com.corvo.abilities.network;

import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.sound.ModSounds;
import com.corvo.abilities.util.BlinkHelper;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class BlinkC2SPacket {
    public static final int COOLDOWN_TICKS = 30; // 1.5 секунды
    public static final DustParticleOptions BLUE_BLINK_PARTICLE =
            new DustParticleOptions(new Vector3f(0.18F, 0.62F, 1.00F), 0.72F);

    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();

    public BlinkC2SPacket() {}

    public BlinkC2SPacket(FriendlyByteBuf buf) {}

    public void toBytes(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player == null || !CorvoData.hasMark(player)) return;

        // Завершаем режим зависания прицела
        CorvoData.setBlinkAiming(player, false);

        ServerLevel level = player.serverLevel();
        long currentTime = level.getGameTime();
        long readyTime = COOLDOWNS.getOrDefault(player.getUUID(), 0L);

        if (currentTime < readyTime) {
            return;
        }

        Vec3 startPos = player.position();
        BlinkHelper.BlinkTarget target = BlinkHelper.findTarget(level, player);
        if (!target.isSafe()) {
            player.displayClientMessage(Component.literal("§cНедостаточно места для Переноса!"), true);
            return;
        }

        Vec3 targetPos = target.position();
        double distance = startPos.distanceTo(targetPos);
        if (distance < 0.35) return;

        // Небольшой аккуратный след дыма + немного синих частичек вдоль пути
        int steps = Math.max(5, Math.min(18, (int) (distance * 0.45)));
        for (int i = 1; i < steps; i++) {
            double t = (double) i / steps;
            double x = startPos.x + (targetPos.x - startPos.x) * t;
            double y = startPos.y + 0.85 + (targetPos.y - startPos.y) * t;
            double z = startPos.z + (targetPos.z - startPos.z) * t;

            level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, 0.09, 0.14, 0.09, 0.005);
            if (i % 2 == 0) {
                level.sendParticles(BLUE_BLINK_PARTICLE, x, y, z, 1, 0.10, 0.16, 0.10, 0.01);
            }
            if (i % 5 == 0) {
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 1, 0.08, 0.12, 0.08, 0.004);
            }
        }

        // Компактная дымка и синие искры в точке старта и прибытия
        level.sendParticles(ParticleTypes.SMOKE, startPos.x, startPos.y + 0.85, startPos.z, 6, 0.18, 0.30, 0.18, 0.015);
        level.sendParticles(BLUE_BLINK_PARTICLE, startPos.x, startPos.y + 0.85, startPos.z, 5, 0.20, 0.32, 0.20, 0.02);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, startPos.x, startPos.y + 0.85, startPos.z, 2, 0.14, 0.24, 0.14, 0.01);
        level.playSound(null, startPos.x, startPos.y, startPos.z, ModSounds.BLINK.get(), SoundSource.PLAYERS, 0.80F, 0.55F);
        level.playSound(null, startPos.x, startPos.y, startPos.z, SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.75F, 0.68F);

        level.sendParticles(ParticleTypes.SMOKE, targetPos.x, targetPos.y + 0.85, targetPos.z, 6, 0.18, 0.30, 0.18, 0.015);
        level.sendParticles(BLUE_BLINK_PARTICLE, targetPos.x, targetPos.y + 0.85, targetPos.z, 5, 0.20, 0.32, 0.20, 0.02);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, targetPos.x, targetPos.y + 0.85, targetPos.z, 2, 0.14, 0.24, 0.14, 0.01);
        level.playSound(null, targetPos.x, targetPos.y, targetPos.z, ModSounds.BLINK.get(), SoundSource.PLAYERS, 0.85F, 0.68F);
        level.playSound(null, targetPos.x, targetPos.y, targetPos.z, SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.70F, 0.82F);

        int dashTicks = Math.max(4, Math.min(8, (int) (distance / 7.0) + 3));
        CorvoData.startServerBlinkDash(player, startPos, targetPos, dashTicks);

        // Персонаж становится полностью невидимым на время телепортации для всех игроков
        ModMessages.sendToTrackingAndSelf(new SyncBlinkShadowS2CPacket(player.getId(), dashTicks + 1), player);
        ModMessages.sendToPlayer(new BlinkEffectS2CPacket(startPos, targetPos, dashTicks, COOLDOWN_TICKS), player);

        COOLDOWNS.put(player.getUUID(), currentTime + COOLDOWN_TICKS);
    }
}
