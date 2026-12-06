package com.corvo.abilities.network;

import com.corvo.abilities.client.ClientAbilityState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class BlinkEffectS2CPacket {
    private final double startX, startY, startZ;
    private final double targetX, targetY, targetZ;
    private final int dashTicks;
    private final int cooldownTicks;

    public BlinkEffectS2CPacket(Vec3 start, Vec3 target, int dashTicks, int cooldownTicks) {
        this.startX = start.x;
        this.startY = start.y;
        this.startZ = start.z;
        this.targetX = target.x;
        this.targetY = target.y;
        this.targetZ = target.z;
        this.dashTicks = dashTicks;
        this.cooldownTicks = cooldownTicks;
    }

    public BlinkEffectS2CPacket(FriendlyByteBuf buf) {
        this.startX = buf.readDouble();
        this.startY = buf.readDouble();
        this.startZ = buf.readDouble();
        this.targetX = buf.readDouble();
        this.targetY = buf.readDouble();
        this.targetZ = buf.readDouble();
        this.dashTicks = buf.readInt();
        this.cooldownTicks = buf.readInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.startX);
        buf.writeDouble(this.startY);
        buf.writeDouble(this.startZ);
        buf.writeDouble(this.targetX);
        buf.writeDouble(this.targetY);
        buf.writeDouble(this.targetZ);
        buf.writeInt(this.dashTicks);
        buf.writeInt(this.cooldownTicks);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        Vec3 start = new Vec3(this.startX, this.startY, this.startZ);
        Vec3 target = new Vec3(this.targetX, this.targetY, this.targetZ);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientAbilityState.triggerBlinkDash(start, target, this.dashTicks, this.cooldownTicks)
        );
    }
}
