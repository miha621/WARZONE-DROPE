package com.corvo.abilities.network;

import com.corvo.abilities.CorvoAbilitiesMod;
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
                .named(new ResourceLocation(CorvoAbilitiesMod.MOD_ID, "messages"))
                .networkProtocolVersion(() -> "3.3")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        INSTANCE = net;

        net.messageBuilder(BlinkC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(BlinkC2SPacket::new)
                .encoder(BlinkC2SPacket::toBytes)
                .consumerMainThread(BlinkC2SPacket::handle)
                .add();

        net.messageBuilder(BlinkAimStateC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(BlinkAimStateC2SPacket::new)
                .encoder(BlinkAimStateC2SPacket::toBytes)
                .consumerMainThread(BlinkAimStateC2SPacket::handle)
                .add();

        net.messageBuilder(DoubleJumpC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(DoubleJumpC2SPacket::new)
                .encoder(DoubleJumpC2SPacket::toBytes)
                .consumerMainThread(DoubleJumpC2SPacket::handle)
                .add();

        net.messageBuilder(ToggleDarkVisionC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ToggleDarkVisionC2SPacket::new)
                .encoder(ToggleDarkVisionC2SPacket::toBytes)
                .consumerMainThread(ToggleDarkVisionC2SPacket::handle)
                .add();

        net.messageBuilder(ToggleInvisibilityC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ToggleInvisibilityC2SPacket::new)
                .encoder(ToggleInvisibilityC2SPacket::toBytes)
                .consumerMainThread(ToggleInvisibilityC2SPacket::handle)
                .add();

        net.messageBuilder(MorphC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(MorphC2SPacket::new)
                .encoder(MorphC2SPacket::toBytes)
                .consumerMainThread(MorphC2SPacket::handle)
                .add();

        net.messageBuilder(SyncMarkS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncMarkS2CPacket::new)
                .encoder(SyncMarkS2CPacket::toBytes)
                .consumerMainThread(SyncMarkS2CPacket::handle)
                .add();

        net.messageBuilder(BlinkEffectS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(BlinkEffectS2CPacket::new)
                .encoder(BlinkEffectS2CPacket::toBytes)
                .consumerMainThread(BlinkEffectS2CPacket::handle)
                .add();

        net.messageBuilder(SyncBlinkShadowS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncBlinkShadowS2CPacket::new)
                .encoder(SyncBlinkShadowS2CPacket::toBytes)
                .consumerMainThread(SyncBlinkShadowS2CPacket::handle)
                .add();

        net.messageBuilder(SyncInvisibilityS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncInvisibilityS2CPacket::new)
                .encoder(SyncInvisibilityS2CPacket::toBytes)
                .consumerMainThread(SyncInvisibilityS2CPacket::handle)
                .add();

        net.messageBuilder(SyncMorphS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncMorphS2CPacket::new)
                .encoder(SyncMorphS2CPacket::toBytes)
                .consumerMainThread(SyncMorphS2CPacket::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        if (INSTANCE != null) {
            INSTANCE.sendToServer(message);
        }
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        if (INSTANCE != null) {
            INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), message);
        }
    }

    public static <MSG> void sendToTrackingAndSelf(MSG message, ServerPlayer player) {
        if (INSTANCE != null) {
            INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), message);
        }
    }
}
