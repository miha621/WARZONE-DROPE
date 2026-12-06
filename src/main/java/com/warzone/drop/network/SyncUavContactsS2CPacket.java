package com.warzone.drop.network;

import com.warzone.drop.client.ClientDropState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class SyncUavContactsS2CPacket {
    private final List<Float> relX;
    private final List<Float> relZ;
    private final List<Boolean> isPlayer;

    public SyncUavContactsS2CPacket(List<Float> relX, List<Float> relZ, List<Boolean> isPlayer) {
        this.relX = relX;
        this.relZ = relZ;
        this.isPlayer = isPlayer;
    }

    public SyncUavContactsS2CPacket(FriendlyByteBuf buf) {
        int n = buf.readInt();
        this.relX = new ArrayList<>(n);
        this.relZ = new ArrayList<>(n);
        this.isPlayer = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            this.relX.add(buf.readFloat());
            this.relZ.add(buf.readFloat());
            this.isPlayer.add(buf.readBoolean());
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        int n = relX.size();
        buf.writeInt(n);
        for (int i = 0; i < n; i++) {
            buf.writeFloat(relX.get(i));
            buf.writeFloat(relZ.get(i));
            buf.writeBoolean(isPlayer.get(i));
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientDropState.updateUavContacts(relX, relZ, isPlayer));
    }
}
