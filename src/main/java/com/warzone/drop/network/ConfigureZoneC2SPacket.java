package com.warzone.drop.network;

import com.warzone.drop.data.GasZoneManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigureZoneC2SPacket {
    private final double centerX, centerZ;
    private final float startRadius, finalRadius;
    private final int totalStages, waitSeconds, shrinkSeconds;
    private final float baseDamage;
    private final int mode;

    public ConfigureZoneC2SPacket(double centerX, double centerZ, float startRadius, float finalRadius,
                                  int totalStages, int waitSeconds, int shrinkSeconds,
                                  float baseDamage, int mode) {
        this.centerX = centerX; this.centerZ = centerZ;
        this.startRadius = startRadius; this.finalRadius = finalRadius;
        this.totalStages = totalStages; this.waitSeconds = waitSeconds;
        this.shrinkSeconds = shrinkSeconds; this.baseDamage = baseDamage;
        this.mode = mode;
    }

    public ConfigureZoneC2SPacket(FriendlyByteBuf buf) {
        this.centerX = buf.readDouble(); this.centerZ = buf.readDouble();
        this.startRadius = buf.readFloat(); this.finalRadius = buf.readFloat();
        this.totalStages = buf.readInt(); this.waitSeconds = buf.readInt();
        this.shrinkSeconds = buf.readInt(); this.baseDamage = buf.readFloat();
        this.mode = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(centerX); buf.writeDouble(centerZ);
        buf.writeFloat(startRadius); buf.writeFloat(finalRadius);
        buf.writeInt(totalStages); buf.writeInt(waitSeconds);
        buf.writeInt(shrinkSeconds); buf.writeFloat(baseDamage);
        buf.writeInt(mode);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (mode == 2) {
            GasZoneManager.stopZone(sp.serverLevel());
            sp.displayClientMessage(Component.literal("§c[ГАЗОВАЯ ЗОНА] §fЗона остановлена."), true);
        } else if (mode == 1) {
            GasZoneManager.startZone(sp.serverLevel(), centerX, centerZ, startRadius, finalRadius,
                    totalStages, waitSeconds, shrinkSeconds, baseDamage);
        } else {
            GasZoneManager.updateConfig(centerX, centerZ, startRadius, finalRadius,
                    totalStages, waitSeconds, shrinkSeconds, baseDamage);
            sp.displayClientMessage(Component.literal("§a[ГЕНЕРАТОР ЗОНЫ] §fПараметры сохранены (стоп-радиус: " + (int) finalRadius + "м)."), true);
        }
    }
}
