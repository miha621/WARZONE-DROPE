package com.corvo.abilities.network;

import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.sound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public class ToggleInvisibilityC2SPacket {
    public ToggleInvisibilityC2SPacket() {}

    public ToggleInvisibilityC2SPacket(FriendlyByteBuf buf) {}

    public void toBytes(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player == null || !CorvoData.hasMark(player)) return;

        boolean nextState = !CorvoData.isInvisible(player);
        CorvoData.setInvisible(player, nextState);

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.35, 0.5, 0.35, 0.03);
        level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.0, player.getZ(), 14, 0.3, 0.5, 0.3, 0.04);

        if (nextState) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.INVISIBILITY,
                    MobEffectInstance.INFINITE_DURATION,
                    0,
                    false,
                    false,
                    false
            ));
            List<Mob> nearbyMobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0));
            for (Mob mob : nearbyMobs) {
                if (mob.getTarget() == player) {
                    mob.setTarget(null);
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.INVISIBILITY_ON.get(), SoundSource.PLAYERS, 0.7F, 0.85F);
            player.displayClientMessage(Component.literal("§3Невидимость: ВКЛ §7(бесшумные шаги)"), true);
        } else {
            player.removeEffect(MobEffects.INVISIBILITY);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.INVISIBILITY_OFF.get(), SoundSource.PLAYERS, 0.7F, 1.05F);
            player.displayClientMessage(Component.literal("§7Невидимость: ВЫКЛ"), true);
        }
    }
}
