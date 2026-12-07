package com.warzone.drop.network;

import com.warzone.drop.command.ModCommands;
import com.warzone.drop.data.DropManager;
import com.warzone.drop.data.GasZoneManager;
import com.warzone.drop.data.GulagManager;
import com.warzone.drop.data.TeamManager;
import com.warzone.drop.data.WarzonePlayerData;
import com.warzone.drop.entity.GasMissileEntity;
import com.warzone.drop.entity.LoadoutCrateEntity;
import com.warzone.drop.entity.ModEntities;
import com.warzone.drop.item.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class TestActionC2SPacket {
    public static final int TEST_FULL_DROP_CUTSCENE = 0;
    public static final int TEST_FAST_C130 = 1;
    public static final int TEST_MISSILE_CUTSCENE = 2;
    public static final int TEST_HELI_VICTORY = 3;
    public static final int TEST_GULAG_BOSS = 4;
    public static final int TEST_GULAG_PVP = 5;
    public static final int TEST_PARACHUTE_DEPLOY = 6;
    public static final int TEST_DOWNED_SYRINGE = 7;
    public static final int TEST_TEAM_REVEAL = 8;
    public static final int TEST_LOADOUT_CRATE = 9;
    public static final int TEST_SET_CUSTOM_GULAG = 10;
    public static final int TEST_RESET_AUTO_GULAG = 11;
    public static final int TEST_STOP_ALL = 12;
    public static final int TEST_BUILD_GULAG_LOCATION = 13;

    private final int action;

    public TestActionC2SPacket(int action) { this.action = action; }
    public TestActionC2SPacket(FriendlyByteBuf buf) { this.action = buf.readInt(); }
    public void toBytes(FriendlyByteBuf buf) { buf.writeInt(action); }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sp = ctx.get().getSender();
        if (sp == null) return;
        ServerLevel sl = sp.serverLevel();

        switch (action) {
            case TEST_FULL_DROP_CUTSCENE -> {
                double cx = sp.getX(), cz = sp.getZ();
                DropManager.startDropSequence(sp, cx - 220, cz - 220, cx + 220, cz + 220,
                        235.0, 1.4F, DropManager.TARGET_SELF, true, true, 6);
                sp.displayClientMessage(Component.literal("§a[ТЕСТ] §fЗапущена полная кат-сцена: Погрузка → Бункер → C-130!"), true);
            }
            case TEST_FAST_C130 -> {
                double cx = sp.getX(), cz = sp.getZ();
                DropManager.startDropSequence(sp, cx - 220, cz - 220, cx + 220, cz + 220,
                        235.0, 1.4F, DropManager.TARGET_SELF, true, false, 3);
                sp.displayClientMessage(Component.literal("§e[ТЕСТ] §fЗапущен быстрый тест самолёта C-130!"), true);
            }
            case TEST_MISSILE_CUTSCENE -> {
                Vec3 look = new Vec3(sp.getLookAngle().x, 0.0, sp.getLookAngle().z);
                if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
                else look = look.normalize();
                double lx = sp.getX() + look.x * 26.0;
                double lz = sp.getZ() + look.z * 26.0;
                double ix = sp.getX() + look.x * 92.0;
                double iz = sp.getZ() + look.z * 92.0;
                sl.getChunk((int) lx >> 4, (int) lz >> 4);
                sl.getChunk((int) ix >> 4, (int) iz >> 4);
                int ly = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) lx, (int) lz);
                int iy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) ix, (int) iz);
                GasMissileEntity missile = ModEntities.GAS_MISSILE.get().create(sl);
                if (missile != null) {
                    missile.configure(new Vec3(lx, ly, lz), new Vec3(ix, iy, iz), false, true);
                    sl.addFreshEntity(missile);
                }
                sp.displayClientMessage(Component.literal("§c[ТЕСТ] §fЗапуск 3D баллистической газовой ракеты из бункера!"), true);
            }
            case TEST_HELI_VICTORY -> {
                ModCommands.launchExtractionForPlayerTeam(sp);
                sp.displayClientMessage(Component.literal("§6[ТЕСТ] §fЗапущена финальная кат-сцена с вертолётом Black Hawk!"), true);
            }
            case TEST_GULAG_BOSS -> GulagManager.startTestGulagBoss(sp);
            case TEST_GULAG_PVP -> GulagManager.startTestGulagPvp(sp);
            case TEST_PARACHUTE_DEPLOY -> {
                sp.teleportTo(sl, sp.getX(), Math.min(sl.getMaxBuildHeight() - 12, sp.getY() + 72.0), sp.getZ(), sp.getYRot(), 15.0F);
                DropManager.deployAirRespawnWithParachute(sp);
            }
            case TEST_DOWNED_SYRINGE -> {
                if (!WarzonePlayerData.hasSelfReviveSyringe(sp)) {
                    ItemStack syr = new ItemStack(ModItems.SELF_REVIVE.get());
                    if (!sp.getInventory().add(syr)) sp.drop(syr, false);
                }
                WarzonePlayerData.enterDownedState(sp, null);
                sp.displayClientMessage(Component.literal("§c[ТЕСТ] §fНокаут активирован — зажмите [R] чтобы протестировать 3D-шприц!"), true);
            }
            case TEST_TEAM_REVEAL -> TeamManager.triggerTeamRevealNow(sl);
            case TEST_LOADOUT_CRATE -> {
                Vec3 look = sp.getLookAngle();
                double tx = sp.getX() + look.x * 10.0;
                double tz = sp.getZ() + look.z * 10.0;
                LoadoutCrateEntity crate = ModEntities.LOADOUT_CRATE.get().create(sl);
                if (crate != null) {
                    crate.setPos(tx, Math.min(sl.getMaxBuildHeight() - 6, sp.getY() + 34.0), tz);
                    sl.addFreshEntity(crate);
                }
                sp.displayClientMessage(Component.literal("§a[ТЕСТ] §fЯщик снабжения (Loadout) сброшен на парашюте!"), true);
            }
            case TEST_SET_CUSTOM_GULAG -> GulagManager.setCustomArenaAtPlayer(sp);
            case TEST_RESET_AUTO_GULAG -> GulagManager.resetToAutoArena(sp);
            case TEST_BUILD_GULAG_LOCATION -> GulagManager.buildGulagLocationNearPlayer(sp);
            case TEST_STOP_ALL -> {
                GulagManager.forceStopAll(sl);
                DropManager.stopActiveDrop(sl);
                GasZoneManager.stopZone(sl);
                sp.displayClientMessage(Component.literal("§c[ТЕСТ] §fВсе тесты, кат-сцены, зона и ГУЛАГ остановлены (лут возвращён)!"), true);
            }
            default -> {}
        }
    }
}
