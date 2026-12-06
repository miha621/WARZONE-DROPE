package com.corvo.abilities.network;

import com.corvo.abilities.data.CorvoData;
import com.corvo.abilities.sound.ModSounds;
import com.corvo.abilities.util.MorphHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

public class MorphC2SPacket {
    private final String entityId;

    public MorphC2SPacket(String entityId) {
        this.entityId = entityId == null ? "" : entityId;
    }

    public MorphC2SPacket(FriendlyByteBuf buf) {
        this.entityId = buf.readUtf(128);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.entityId, 128);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        ServerPlayer player = supplier.get().getSender();
        if (player == null || !CorvoData.hasMark(player)) return;
        if (!MorphHelper.isValidMorphId(this.entityId)) return;

        CorvoData.setMorph(player, this.entityId);

        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY() + 0.7, player.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 0.7, player.getZ(), 14, 0.35, 0.45, 0.35, 0.03);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.MORPH.get(), SoundSource.PLAYERS, 0.8F, 1.15F);

        if (this.entityId.isEmpty()) {
            player.displayClientMessage(Component.literal("§7Вы вернулись в облик человека."), true);
        } else {
            ResourceLocation rl = ResourceLocation.tryParse(this.entityId);
            EntityType<?> type = rl != null ? ForgeRegistries.ENTITY_TYPES.getValue(rl) : null;
            String name = type != null ? type.getDescription().getString() : this.entityId;
            String perk = MorphHelper.getAbilityDescription(type);
            player.displayClientMessage(Component.literal("§6Облик: §f" + name + " §7(" + perk + ")"), true);
        }
    }
}
