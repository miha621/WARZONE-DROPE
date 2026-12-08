package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncLootMapS2CPacket {
    private final boolean autoSpawn;
    private final int shopCount;
    private final int boxCount;
    private final int legendaryPct;
    private final int[] shopXs, shopZs;
    private final int[] boxXs, boxZs;
    private final boolean[] boxLeg;

    public SyncLootMapS2CPacket(boolean autoSpawn, int shopCount, int boxCount, int legendaryPct,
                                int[] shopXs, int[] shopZs, int[] boxXs, int[] boxZs, boolean[] boxLeg) {
        this.autoSpawn = autoSpawn;
        this.shopCount = shopCount;
        this.boxCount = boxCount;
        this.legendaryPct = legendaryPct;
        this.shopXs = shopXs;
        this.shopZs = shopZs;
        this.boxXs = boxXs;
        this.boxZs = boxZs;
        this.boxLeg = boxLeg;
    }

    public SyncLootMapS2CPacket(FriendlyByteBuf buf) {
        this.autoSpawn = buf.readBoolean();
        this.shopCount = buf.readInt();
        this.boxCount = buf.readInt();
        this.legendaryPct = buf.readInt();
        int ns = buf.readVarInt();
        this.shopXs = new int[ns];
        this.shopZs = new int[ns];
        for (int i = 0; i < ns; i++) {
            this.shopXs[i] = buf.readInt();
            this.shopZs[i] = buf.readInt();
        }
        int nb = buf.readVarInt();
        this.boxXs = new int[nb];
        this.boxZs = new int[nb];
        this.boxLeg = new boolean[nb];
        for (int i = 0; i < nb; i++) {
            this.boxXs[i] = buf.readInt();
            this.boxZs[i] = buf.readInt();
            this.boxLeg[i] = buf.readBoolean();
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(autoSpawn);
        buf.writeInt(shopCount);
        buf.writeInt(boxCount);
        buf.writeInt(legendaryPct);
        buf.writeVarInt(shopXs.length);
        for (int i = 0; i < shopXs.length; i++) {
            buf.writeInt(shopXs[i]);
            buf.writeInt(shopZs[i]);
        }
        buf.writeVarInt(boxXs.length);
        for (int i = 0; i < boxXs.length; i++) {
            buf.writeInt(boxXs[i]);
            buf.writeInt(boxZs[i]);
            buf.writeBoolean(boxLeg[i]);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateLootMap(autoSpawn, shopCount, boxCount, legendaryPct,
                        shopXs, shopZs, boxXs, boxZs, boxLeg));
    }
}
