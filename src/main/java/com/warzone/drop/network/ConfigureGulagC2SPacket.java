package com.warzone.drop.network;

import com.warzone.drop.data.GulagManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ConfigureGulagC2SPacket {
    public static final int MODE_SAVE = 0;
    public static final int MODE_BUILD_NOW = 1;
    public static final int MODE_RESET_AUTO = 2;
    public static final int MODE_DELETE_ARENA = 3;

    private final int x, y, z;
    private final boolean enabled;
    private final boolean customCoords;
    private final boolean customBuilding;
    private final boolean autoSurfaceY;
    private final double bossMaxHp;
    private final boolean bossInfiniteHp;
    private final int mode;

    public ConfigureGulagC2SPacket(int x, int y, int z, boolean enabled,
                                   boolean customCoords, boolean customBuilding,
                                   boolean autoSurfaceY, double bossMaxHp, boolean bossInfiniteHp, int mode) {
        this.x = x; this.y = y; this.z = z;
        this.enabled = enabled;
        this.customCoords = customCoords;
        this.customBuilding = customBuilding;
        this.autoSurfaceY = autoSurfaceY;
        this.bossMaxHp = bossMaxHp;
        this.bossInfiniteHp = bossInfiniteHp;
        this.mode = mode;
    }

    public ConfigureGulagC2SPacket(FriendlyByteBuf buf) {
        this.x = buf.readInt(); this.y = buf.readInt(); this.z = buf.readInt();
        this.enabled = buf.readBoolean();
        this.customCoords = buf.readBoolean();
        this.customBuilding = buf.readBoolean();
        this.autoSurfaceY = buf.readBoolean();
        this.bossMaxHp = buf.readDouble();
        this.bossInfiniteHp = buf.readBoolean();
        this.mode = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(x); buf.writeInt(y); buf.writeInt(z);
        buf.writeBoolean(enabled);
        buf.writeBoolean(customCoords);
        buf.writeBoolean(customBuilding);
        buf.writeBoolean(autoSurfaceY);
        buf.writeDouble(bossMaxHp);
        buf.writeBoolean(bossInfiniteHp);
        buf.writeInt(mode);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (mode == MODE_DELETE_ARENA) {
            GulagManager.deleteGulagArena(sp);
        } else if (mode == MODE_RESET_AUTO) {
            GulagManager.resetToAutoArena(sp);
        } else if (mode == MODE_BUILD_NOW) {
            GulagManager.configureAndBuildNow(sp, x, y, z, enabled, customBuilding, autoSurfaceY, bossMaxHp, bossInfiniteHp);
        } else {
            GulagManager.configureFromComputer(sp, x, y, z, enabled, customCoords, customBuilding, autoSurfaceY, bossMaxHp, bossInfiniteHp);
        }
    }
}
