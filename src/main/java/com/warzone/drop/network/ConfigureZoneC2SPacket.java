package com.warzone.drop.network;

import com.warzone.drop.data.GasZoneManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigureZoneC2SPacket {
    private final double centerX, centerZ;
    private final float startRadius;
    private final int totalStages;
    private final int waitSeconds;
    private final int shrinkSeconds;
    private final float baseDamage;
    private final int mode; // 0 = save config only, 1 = start immediately, 2 = stop zone

    public ConfigureZoneC2SPacket(double centerX, double centerZ, float startRadius,
                                  int totalStages, int waitSeconds, int shrinkSeconds,
                                  float baseDamage, int mode) {
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.startRadius = startRadius;
        this.totalStages = totalStages;
        this.waitSeconds = waitSeconds;
        this.shrinkSeconds = shrinkSeconds;
        this.baseDamage = baseDamage;
        this.mode = mode;
    }

    public ConfigureZoneC2SPacket(FriendlyByteBuf buf) {
        this.centerX = buf.readDouble();
        this.centerZ = buf.readDouble();
        this.startRadius = buf.readFloat();
        this.totalStages = buf.readInt();
        this.waitSeconds = buf.readInt();
        this.shrinkSeconds = buf.readInt();
        this.baseDamage = buf.readFloat();
        this.mode = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(centerX);
        buf.writeDouble(centerZ);
        buf.writeFloat(startRadius);
        buf.writeInt(totalStages);
        buf.writeInt(waitSeconds);
        buf.writeInt(shrinkSeconds);
        buf.writeFloat(baseDamage);
        buf.writeInt(mode);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (mode == 2) {
            GasZoneManager.stopZone(sp.serverLevel());
            sp.displayClientMessage(Component.literal("§c[ГАЗОВАЯ ЗОНА] §fЗона остановлена."), true);
        } else if (mode == 1) {
            GasZoneManager.startZone(sp.serverLevel(), centerX, centerZ, startRadius, totalStages, waitSeconds, shrinkSeconds, baseDamage);
        } else {
            GasZoneManager.updateConfig(centerX, centerZ, startRadius, totalStages, waitSeconds, shrinkSeconds, baseDamage);
            sp.displayClientMessage(Component.literal("§a[ГЕНЕРАТОР ЗОНЫ] §fПараметры сохранены (запустится после ракеты)."), true);
        }
    }
}
