package com.warzone.drop.network;

import com.warzone.drop.data.DropManager;
import com.warzone.drop.entity.DropPlaneEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class JumpFromPlaneC2SPacket {
    public JumpFromPlaneC2SPacket() {}
    public JumpFromPlaneC2SPacket(FriendlyByteBuf buf) {}
    public void toBytes(FriendlyByteBuf buf) {}

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        if (sp.getVehicle() instanceof DropPlaneEntity plane
                && plane.getPhase() == DropPlaneEntity.PHASE_DROP_OPEN) {
            DropManager.ejectPlayerFromPlane(sp, plane);
        }
    }
}
