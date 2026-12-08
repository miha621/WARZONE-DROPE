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

    private static int id() { return packetId++; }

    public static void register() {
        SimpleChannel net = NetworkRegistry.ChannelBuilder
                .named(new ResourceLocation(WarzoneDropMod.MOD_ID, "messages"))
                .networkProtocolVersion(() -> "3.6")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        INSTANCE = net;

        net.messageBuilder(StartDropC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(StartDropC2SPacket::new).encoder(StartDropC2SPacket::toBytes).consumerMainThread(StartDropC2SPacket::handle).add();
        net.messageBuilder(StopDropC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(StopDropC2SPacket::new).encoder(StopDropC2SPacket::toBytes).consumerMainThread(StopDropC2SPacket::handle).add();
        net.messageBuilder(JumpFromPlaneC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(JumpFromPlaneC2SPacket::new).encoder(JumpFromPlaneC2SPacket::toBytes).consumerMainThread(JumpFromPlaneC2SPacket::handle).add();
        net.messageBuilder(ParachuteActionC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ParachuteActionC2SPacket::new).encoder(ParachuteActionC2SPacket::toBytes).consumerMainThread(ParachuteActionC2SPacket::handle).add();
        net.messageBuilder(ConfigureZoneC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ConfigureZoneC2SPacket::new).encoder(ConfigureZoneC2SPacket::toBytes).consumerMainThread(ConfigureZoneC2SPacket::handle).add();
        net.messageBuilder(BuyItemC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(BuyItemC2SPacket::new).encoder(BuyItemC2SPacket::toBytes).consumerMainThread(BuyItemC2SPacket::handle).add();
        net.messageBuilder(PlacePingC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(PlacePingC2SPacket::new).encoder(PlacePingC2SPacket::toBytes).consumerMainThread(PlacePingC2SPacket::handle).add();
        net.messageBuilder(SelfReviveC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(SelfReviveC2SPacket::new).encoder(SelfReviveC2SPacket::toBytes).consumerMainThread(SelfReviveC2SPacket::handle).add();
        net.messageBuilder(ReviveAllyC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ReviveAllyC2SPacket::new).encoder(ReviveAllyC2SPacket::toBytes).consumerMainThread(ReviveAllyC2SPacket::handle).add();
        net.messageBuilder(TeamActionC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(TeamActionC2SPacket::new).encoder(TeamActionC2SPacket::toBytes).consumerMainThread(TeamActionC2SPacket::handle).add();
        net.messageBuilder(TestActionC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(TestActionC2SPacket::new).encoder(TestActionC2SPacket::toBytes).consumerMainThread(TestActionC2SPacket::handle).add();
        net.messageBuilder(ConfigureGulagC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ConfigureGulagC2SPacket::new).encoder(ConfigureGulagC2SPacket::toBytes).consumerMainThread(ConfigureGulagC2SPacket::handle).add();
        net.messageBuilder(ActivateUavC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ActivateUavC2SPacket::new).encoder(ActivateUavC2SPacket::toBytes).consumerMainThread(ActivateUavC2SPacket::handle).add();
        net.messageBuilder(ConfigureLootC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(ConfigureLootC2SPacket::new).encoder(ConfigureLootC2SPacket::toBytes).consumerMainThread(ConfigureLootC2SPacket::handle).add();

        net.messageBuilder(SyncPlayerDropStateS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncPlayerDropStateS2CPacket::new).encoder(SyncPlayerDropStateS2CPacket::toBytes).consumerMainThread(SyncPlayerDropStateS2CPacket::handle).add();
        net.messageBuilder(SyncGasZoneS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncGasZoneS2CPacket::new).encoder(SyncGasZoneS2CPacket::toBytes).consumerMainThread(SyncGasZoneS2CPacket::handle).add();
        net.messageBuilder(SyncPlayerWarzoneHudS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncPlayerWarzoneHudS2CPacket::new).encoder(SyncPlayerWarzoneHudS2CPacket::toBytes).consumerMainThread(SyncPlayerWarzoneHudS2CPacket::handle).add();
        net.messageBuilder(SyncUavContactsS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncUavContactsS2CPacket::new).encoder(SyncUavContactsS2CPacket::toBytes).consumerMainThread(SyncUavContactsS2CPacket::handle).add();
        net.messageBuilder(SyncPingS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncPingS2CPacket::new).encoder(SyncPingS2CPacket::toBytes).consumerMainThread(SyncPingS2CPacket::handle).add();
        net.messageBuilder(SyncGasMaskAnimS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncGasMaskAnimS2CPacket::new).encoder(SyncGasMaskAnimS2CPacket::toBytes).consumerMainThread(SyncGasMaskAnimS2CPacket::handle).add();
        net.messageBuilder(SyncDownedStateS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncDownedStateS2CPacket::new).encoder(SyncDownedStateS2CPacket::toBytes).consumerMainThread(SyncDownedStateS2CPacket::handle).add();
        net.messageBuilder(SyncReviveProgressS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncReviveProgressS2CPacket::new).encoder(SyncReviveProgressS2CPacket::toBytes).consumerMainThread(SyncReviveProgressS2CPacket::handle).add();
        net.messageBuilder(SyncTeamsS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncTeamsS2CPacket::new).encoder(SyncTeamsS2CPacket::toBytes).consumerMainThread(SyncTeamsS2CPacket::handle).add();
        net.messageBuilder(SyncTeamRevealS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncTeamRevealS2CPacket::new).encoder(SyncTeamRevealS2CPacket::toBytes).consumerMainThread(SyncTeamRevealS2CPacket::handle).add();
        net.messageBuilder(SyncGulagStateS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncGulagStateS2CPacket::new).encoder(SyncGulagStateS2CPacket::toBytes).consumerMainThread(SyncGulagStateS2CPacket::handle).add();
        net.messageBuilder(PlayCutsceneSoundS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(PlayCutsceneSoundS2CPacket::new).encoder(PlayCutsceneSoundS2CPacket::toBytes).consumerMainThread(PlayCutsceneSoundS2CPacket::handle).add();
        net.messageBuilder(SyncLootMapS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(SyncLootMapS2CPacket::new).encoder(SyncLootMapS2CPacket::toBytes).consumerMainThread(SyncLootMapS2CPacket::handle).add();
    }

    public static <MSG> void sendToServer(MSG msg) { if (INSTANCE != null) INSTANCE.sendToServer(msg); }
    public static <MSG> void sendToPlayer(MSG msg, ServerPlayer player) { if (INSTANCE != null) INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), msg); }
    public static <MSG> void sendToTrackingAndSelf(MSG msg, ServerPlayer player) { if (INSTANCE != null) INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), msg); }
}
