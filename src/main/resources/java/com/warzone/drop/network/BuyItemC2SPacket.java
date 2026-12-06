package com.warzone.drop.network;

import com.warzone.drop.data.WarzonePlayerData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class BuyItemC2SPacket {
    private final int itemId;

    public BuyItemC2SPacket(int itemId) { this.itemId = itemId; }
    public BuyItemC2SPacket(FriendlyByteBuf buf) { this.itemId = buf.readInt(); }
    public void toBytes(FriendlyByteBuf buf) { buf.writeInt(this.itemId); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp != null) WarzonePlayerData.handleBuyStationPurchase(sp, this.itemId);
    }
}
