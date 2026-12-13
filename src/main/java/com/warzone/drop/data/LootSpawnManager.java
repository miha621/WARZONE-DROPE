package com.warzone.drop.data;

import com.warzone.drop.WarzoneDropMod;
import com.warzone.drop.block.BuyStationBlock;
import com.warzone.drop.block.ModBlocks;
import com.warzone.drop.block.SupplyBoxBlock;
import com.warzone.drop.network.ModMessages;
import com.warzone.drop.network.SyncLootMapS2CPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Оптимизированный серверный менеджер авто-спавна Станций покупок и Тактических ящиков лута (v3.6.0):
 * - 0 тиков нагрузки на сервер (нет ServerTickEvent, нет BlockEntity, нет сканирования чанков!).
 * - Равномерное распределение точек по золотому углу внутри круга газовой зоны без наложения и спавна в воде/лаве/ГУЛАГе.
 * - Мгновенная очистка всех заспавненных станций и ящиков одной кнопкой.
 */
@Mod.EventBusSubscriber(modid = WarzoneDropMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class LootSpawnManager {
    private static final double GOLDEN_ANGLE = 2.399963229728653;
    private static final Direction[] HORIZ_DIRS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final Random RNG = new Random();

    public static boolean autoSpawnOnMatchStart = true;
    public static int cfgBuyStationCount = 4;
    public static int cfgSupplyBoxCount = 24;
    public static int cfgLegendaryChancePct = 20;

    private static final List<BlockPos> SPAWNED_SHOPS = new ArrayList<>();
    private static final List<BlockPos> SPAWNED_BOXES = new ArrayList<>();
    private static final List<Boolean> SPAWNED_BOX_LEGENDARY = new ArrayList<>();

    public static void updateConfig(ServerLevel sl, boolean autoSpawn, int shopCount, int boxCount, int legPct) {
        autoSpawnOnMatchStart = autoSpawn;
        cfgBuyStationCount = Mth.clamp(shopCount, 0, 24);
        cfgSupplyBoxCount = Mth.clamp(boxCount, 0, 120);
        cfgLegendaryChancePct = Mth.clamp(legPct, 0, 100);
        if (sl != null) broadcastLootMap(sl);
    }

    /**
     * Быстро спавнит Станции покупок и Тактические ящики равномерно внутри радиуса газовой зоны!
     */
    public static void spawnLootAndShopsInZone(ServerLevel sl, double cx, double cz, float radius, ServerPlayer requester) {
        if (sl == null) return;
        clearAllSpawned(sl, false);

        float usableR = Math.max(18.0F, radius * 0.88F);
        double baseAngle = RNG.nextDouble() * Math.PI * 2.0;

        int placedShops = 0;
        for (int i = 0; i < cfgBuyStationCount; i++) {
            BlockPos pos = findSpreadSurfacePos(sl, cx, cz, usableR, i, cfgBuyStationCount, baseAngle, true, 16.0);
            if (pos != null) {
                Direction dir = HORIZ_DIRS[RNG.nextInt(4)];
                BlockState shopState = ModBlocks.BUY_STATION.get().defaultBlockState().setValue(BuyStationBlock.FACING, dir);
                sl.setBlock(pos, shopState, Block.UPDATE_CLIENTS);
                SPAWNED_SHOPS.add(pos.immutable());
                placedShops++;
            }
        }

        double boxBaseAngle = baseAngle + 1.15;
        int placedBoxes = 0;
        int placedGold = 0;
        for (int i = 0; i < cfgSupplyBoxCount; i++) {
            BlockPos pos = findSpreadSurfacePos(sl, cx, cz, usableR, i, cfgSupplyBoxCount, boxBaseAngle, false, 6.0);
            if (pos != null) {
                boolean isLeg = RNG.nextInt(100) < cfgLegendaryChancePct;
                Direction dir = HORIZ_DIRS[RNG.nextInt(4)];
                BlockState boxState = ModBlocks.SUPPLY_BOX.get().defaultBlockState()
                        .setValue(SupplyBoxBlock.FACING, dir)
                        .setValue(SupplyBoxBlock.LEGENDARY, isLeg)
                        .setValue(SupplyBoxBlock.OPENED, false);
                sl.setBlock(pos, boxState, Block.UPDATE_CLIENTS);
                SPAWNED_BOXES.add(pos.immutable());
                SPAWNED_BOX_LEGENDARY.add(isLeg);
                placedBoxes++;
                if (isLeg) placedGold++;
            }
        }

        broadcastLootMap(sl);

        Component msg = Component.literal(String.format(
                "§b[КАРТА ЛУТА] §fЗаспавнено: §b%d ст. покупок §fи §e%d ящиков §7(золотых: §6%d§7)!",
                placedShops, placedBoxes, placedGold));
        if (requester != null) {
            requester.displayClientMessage(msg, false);
        } else {
            for (ServerPlayer sp : sl.players()) sp.displayClientMessage(msg, false);
        }
    }

    /**
     * Точечная установка 1 станции покупок или 1 ящика с лутом по клику ЛКМ на карте компьютера!
     * placeType: 0 = Станция покупок, 1 = Синий ящик, 2 = Золотой легендарный ящик
     */
    public static void placeSingleAt(ServerLevel sl, ServerPlayer sp, int x, int z, int placeType) {
        if (sl == null) return;
        BlockPos pos = findSafeSurfaceAtXZ(sl, x, z, placeType == 0);
        if (pos == null) {
            if (sp != null) {
                sp.displayClientMessage(Component.literal("§c[ЛУТ] §fВ точке (" + x + ", " + z + ") нельзя поставить объект (вода/лава/препятствие)."), true);
            }
            return;
        }
        Direction dir = HORIZ_DIRS[RNG.nextInt(4)];
        if (placeType == 0) {
            sl.setBlock(pos, ModBlocks.BUY_STATION.get().defaultBlockState().setValue(BuyStationBlock.FACING, dir), Block.UPDATE_CLIENTS);
            SPAWNED_SHOPS.add(pos.immutable());
            if (sp != null) sp.displayClientMessage(Component.literal("§b[СТАНЦИЯ] §fСтанция покупок поставлена в (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")!"), true);
        } else {
            boolean leg = (placeType == 2);
            sl.setBlock(pos, ModBlocks.SUPPLY_BOX.get().defaultBlockState()
                    .setValue(SupplyBoxBlock.FACING, dir)
                    .setValue(SupplyBoxBlock.LEGENDARY, leg)
                    .setValue(SupplyBoxBlock.OPENED, false), Block.UPDATE_CLIENTS);
            SPAWNED_BOXES.add(pos.immutable());
            SPAWNED_BOX_LEGENDARY.add(leg);
            if (sp != null) sp.displayClientMessage(Component.literal((leg ? "§6[★ ЗОЛОТОЙ ЯЩИК]" : "§b[ЯЩИК ЛУТА]")
                    + " §fПоставлен в (" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ")!"), true);
        }
        broadcastLootMap(sl);
    }

    public static void registerManualBuyStation(ServerLevel sl, BlockPos pos) {
        BlockPos imm = pos.immutable();
        if (!SPAWNED_SHOPS.contains(imm)) {
            SPAWNED_SHOPS.add(imm);
            broadcastLootMap(sl);
        }
    }

    public static void unregisterBuyStation(ServerLevel sl, BlockPos pos) {
        if (SPAWNED_SHOPS.remove(pos)) {
            broadcastLootMap(sl);
        }
    }

    public static void registerManualSupplyBox(ServerLevel sl, BlockPos pos, boolean legendary) {
        BlockPos imm = pos.immutable();
        if (!SPAWNED_BOXES.contains(imm)) {
            SPAWNED_BOXES.add(imm);
            SPAWNED_BOX_LEGENDARY.add(legendary);
            broadcastLootMap(sl);
        }
    }

    public static void onSupplyBoxOpened(ServerLevel sl, BlockPos pos) {
        for (int i = 0; i < SPAWNED_BOXES.size(); i++) {
            if (SPAWNED_BOXES.get(i).equals(pos)) {
                SPAWNED_BOXES.remove(i);
                SPAWNED_BOX_LEGENDARY.remove(i);
                broadcastLootMap(sl);
                return;
            }
        }
    }

    public static void clearAllSpawned(ServerLevel sl, boolean announce) {
        if (sl != null) {
            BlockState air = Blocks.AIR.defaultBlockState();
            for (BlockPos p : SPAWNED_SHOPS) {
                if (sl.getBlockState(p).is(ModBlocks.BUY_STATION.get())) {
                    sl.setBlock(p, air, Block.UPDATE_CLIENTS);
                }
            }
            for (BlockPos p : SPAWNED_BOXES) {
                if (sl.getBlockState(p).is(ModBlocks.SUPPLY_BOX.get())) {
                    sl.setBlock(p, air, Block.UPDATE_CLIENTS);
                }
            }
        }
        SPAWNED_SHOPS.clear();
        SPAWNED_BOXES.clear();
        SPAWNED_BOX_LEGENDARY.clear();
        if (sl != null) {
            broadcastLootMap(sl);
            if (announce) {
                for (ServerPlayer sp : sl.players()) {
                    sp.displayClientMessage(Component.literal("§c[КАРТА ЛУТА] §fВсе авто-станции покупок и ящики удалены с карты!"), true);
                }
            }
        }
    }

    private static BlockPos findSpreadSurfacePos(ServerLevel sl, double cx, double cz, float maxR,
                                                 int idx, int total, double baseAngle,
                                                 boolean needTwoBlocksHigh, double minSpacing) {
        double minSpacingSq = minSpacing * minSpacing;
        double frac = (idx + 0.5) / Math.max(1.0, (double) total);
        double idealR = maxR * (0.14 + 0.84 * Math.sqrt(frac));

        for (int attempt = 0; attempt < 12; attempt++) {
            double jitterR = (attempt == 0) ? idealR : (maxR * (0.10 + 0.88 * RNG.nextDouble()));
            double angle = baseAngle + idx * GOLDEN_ANGLE + attempt * 0.83 + (RNG.nextDouble() - 0.5) * 0.35;
            int bx = Mth.floor(cx + Math.cos(angle) * jitterR);
            int bz = Mth.floor(cz + Math.sin(angle) * jitterR);

            if (isTooClose(bx, bz, minSpacingSq)) continue;

            BlockPos candidate = findSafeSurfaceAtXZ(sl, bx, bz, needTwoBlocksHigh);
            if (candidate != null) return candidate;
        }
        return null;
    }

    private static boolean isTooClose(int x, int z, double minDistSq) {
        for (BlockPos p : SPAWNED_SHOPS) {
            double dx = p.getX() - x, dz = p.getZ() - z;
            if (dx * dx + dz * dz < minDistSq) return true;
        }
        for (BlockPos p : SPAWNED_BOXES) {
            double dx = p.getX() - x, dz = p.getZ() - z;
            if (dx * dx + dz * dz < Math.min(minDistSq, 16.0)) return true;
        }
        return false;
    }

    private static BlockPos findSafeSurfaceAtXZ(ServerLevel sl, int bx, int bz, boolean needTwoBlocksHigh) {
        sl.getChunk(bx >> 4, bz >> 4);
        int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
        if (surfY <= sl.getMinBuildHeight() + 2 || surfY >= sl.getMaxBuildHeight() - 4) return null;

        if (GulagManager.isInsideGulagLocation(bx + 0.5, surfY, bz + 0.5)) return null;

        BlockPos pos = new BlockPos(bx, surfY, bz);
        BlockPos below = pos.below();
        BlockState belowSt = sl.getBlockState(below);
        if (!belowSt.getFluidState().isEmpty() || belowSt.isAir()) return null;
        if (belowSt.is(Blocks.LAVA) || belowSt.is(Blocks.MAGMA_BLOCK) || belowSt.is(Blocks.CACTUS)
                || belowSt.is(BlockTags.LEAVES) || belowSt.is(ModBlocks.BUY_STATION.get())
                || belowSt.is(ModBlocks.SUPPLY_BOX.get())) {
            return null;
        }

        BlockState atSt = sl.getBlockState(pos);
        if (!atSt.getFluidState().isEmpty() || (!atSt.isAir() && !atSt.canBeReplaced())) return null;
        if (needTwoBlocksHigh) {
            BlockState aboveSt = sl.getBlockState(pos.above());
            if (!aboveSt.isAir() && !aboveSt.canBeReplaced()) return null;
        }
        return pos;
    }

    public static SyncLootMapS2CPacket buildPacket() {
        int ns = SPAWNED_SHOPS.size();
        int[] sx = new int[ns], sz = new int[ns];
        for (int i = 0; i < ns; i++) {
            sx[i] = SPAWNED_SHOPS.get(i).getX();
            sz[i] = SPAWNED_SHOPS.get(i).getZ();
        }
        int nb = SPAWNED_BOXES.size();
        int[] bx = new int[nb], bz = new int[nb];
        boolean[] bLeg = new boolean[nb];
        for (int i = 0; i < nb; i++) {
            bx[i] = SPAWNED_BOXES.get(i).getX();
            bz[i] = SPAWNED_BOXES.get(i).getZ();
            bLeg[i] = SPAWNED_BOX_LEGENDARY.get(i);
        }
        return new SyncLootMapS2CPacket(autoSpawnOnMatchStart, cfgBuyStationCount, cfgSupplyBoxCount, cfgLegendaryChancePct,
                sx, sz, bx, bz, bLeg);
    }

    private static void pruneInvalidEntries(ServerLevel sl) {
        if (sl == null) return;
        for (int i = SPAWNED_SHOPS.size() - 1; i >= 0; i--) {
            BlockPos p = SPAWNED_SHOPS.get(i);
            if (sl.isLoaded(p) && !sl.getBlockState(p).is(ModBlocks.BUY_STATION.get())) {
                SPAWNED_SHOPS.remove(i);
            }
        }
        for (int i = SPAWNED_BOXES.size() - 1; i >= 0; i--) {
            BlockPos p = SPAWNED_BOXES.get(i);
            if (sl.isLoaded(p)) {
                BlockState st = sl.getBlockState(p);
                if (!st.is(ModBlocks.SUPPLY_BOX.get()) || st.getValue(SupplyBoxBlock.OPENED)) {
                    SPAWNED_BOXES.remove(i);
                    SPAWNED_BOX_LEGENDARY.remove(i);
                }
            }
        }
    }

    public static void broadcastLootMap(ServerLevel sl) {
        pruneInvalidEntries(sl);
        SyncLootMapS2CPacket pkt = buildPacket();
        for (ServerPlayer sp : sl.players()) {
            ModMessages.sendToPlayer(pkt, sp);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            ModMessages.sendToPlayer(buildPacket(), sp);
        }
    }
}
