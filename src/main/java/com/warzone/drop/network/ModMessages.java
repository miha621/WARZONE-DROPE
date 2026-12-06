package com.warzone.drop.network;

import com.warzone.drop.WarzoneDropMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModMessages {
    private static SimpleChannel INSTANCE;
    private static int packetId = 0;

    private static int id() {
        return packetId++;
    }

    public static void register() {
        SimpleChannel net = NetworkRegistry.ChannelBuilder
                .named(new ResourceLocation(WarzoneDropMod.MOD_ID, "messages"))
                .networkProtocolVersion(() -> "1.0")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        INSTANCE = net;

        net.messageBuilder(StartDropC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(StartDropC2SPacket::new)
                .encoder(StartDropC2SPacket::toBytes)
                .consumerMainThread(StartDropC2SPacket::handle)
                .add();

        net.messageBuilder(StopDropC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(StopDropC2SPacket::new)
                .encoder(StopDropC2SPacket::toBytes)
                .consumerMainThread(StopDropC2SPacket::handle)
                .add();

        net.messageBuilder(JumpFromPlaneC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(JumpFromPlaneC2SPacket::new)
                .encoder(JumpFromPlaneC2SPacket::toBytes)
                .consumerMainThread(JumpFromPlaneC2SPacket::handle)
                .add();

        net.messageBuilder(ParachuteActionC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ParachuteActionC2SPacket::new)
                .encoder(ParachuteActionC2SPacket::toBytes)
                .consumerMainThread(ParachuteActionC2SPacket::handle)
                .add();

        net.messageBuilder(SyncPlayerDropStateS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncPlayerDropStateS2CPacket::new)
                .encoder(SyncPlayerDropStateS2CPacket::toBytes)
                .consumerMainThread(SyncPlayerDropStateS2CPacket::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG msg) {
        if (INSTANCE != null) INSTANCE.sendToServer(msg);
    }

    public static <MSG> void sendToPlayer(MSG msg, ServerPlayer player) {
        if (INSTANCE != null) INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg);
    }

    public static <MSG> void sendToTrackingAndSelf(MSG msg, ServerPlayer player) {
        if (INSTANCE != null) INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg);
    }
}
