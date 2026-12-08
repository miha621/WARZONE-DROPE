package com.warzone.drop.network;

import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.data.LootSpawnManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigureLootC2SPacket {
    public static final int MODE_SAVE = 0;
    public static final int MODE_SPAWN_NOW = 1;
    public static final int MODE_CLEAR = 2;
    public static final int MODE_PLACE_SINGLE = 3;

    private final boolean autoSpawn;
    private final int shopCount;
    private final int boxCount;
    private final int legendaryPct;
    private final int mode;
    private final int targetX;
    private final int targetZ;
    private final int placeType; // 0=Shop, 1=BlueBox, 2=GoldBox

    public ConfigureLootC2SPacket(boolean autoSpawn, int shopCount, int boxCount, int legendaryPct,
                                  int mode, int targetX, int targetZ, int placeType) {
        this.autoSpawn = autoSpawn;
        this.shopCount = shopCount;
        this.boxCount = boxCount;
        this.legendaryPct = legendaryPct;
        this.mode = mode;
        this.targetX = targetX;
        this.targetZ = targetZ;
        this.placeType = placeType;
    }

    public ConfigureLootC2SPacket(FriendlyByteBuf buf) {
        this.autoSpawn = buf.readBoolean();
        this.shopCount = buf.readInt();
        this.boxCount = buf.readInt();
        this.legendaryPct = buf.readInt();
        this.mode = buf.readInt();
        this.targetX = buf.readInt();
        this.targetZ = buf.readInt();
        this.placeType = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(autoSpawn);
        buf.writeInt(shopCount);
        buf.writeInt(boxCount);
        buf.writeInt(legendaryPct);
        buf.writeInt(mode);
        buf.writeInt(targetX);
        buf.writeInt(targetZ);
        buf.writeInt(placeType);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        ServerLevel sl = sp.serverLevel();
        if (mode == MODE_CLEAR) {
            LootSpawnManager.clearAllSpawned(sl, true);
        } else if (mode == MODE_PLACE_SINGLE) {
            LootSpawnManager.placeSingleAt(sl, sp, targetX, targetZ, placeType);
        } else if (mode == MODE_SPAWN_NOW) {
            LootSpawnManager.updateConfig(sl, autoSpawn, shopCount, boxCount, legendaryPct);
            double cx = GasZoneManager.isActive() ? GasZoneManager.getCenterX()
                    : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterX : sp.getX());
            double cz = GasZoneManager.isActive() ? GasZoneManager.getCenterZ()
                    : (GasZoneManager.hasCustomCenter ? GasZoneManager.cfgCenterZ : sp.getZ());
            float rad = GasZoneManager.isActive() ? GasZoneManager.getCurrentRadius() : GasZoneManager.cfgStartRadius;
            LootSpawnManager.spawnLootAndShopsInZone(sl, cx, cz, rad, sp);
        } else {
            LootSpawnManager.updateConfig(sl, autoSpawn, shopCount, boxCount, legendaryPct);
            sp.displayClientMessage(net.minecraft.network.chat.Component.literal(
                    String.format("§a[ЛУТ И МАГАЗИНЫ] §fСохранено: %d станций, %d ящиков (золото %d%%, авто-спавн: %s).",
                            LootSpawnManager.cfgBuyStationCount, LootSpawnManager.cfgSupplyBoxCount,
                            LootSpawnManager.cfgLegendaryChancePct,
                            LootSpawnManager.autoSpawnOnMatchStart ? "ВКЛ" : "ВЫКЛ")), true);
        }
    }
}
