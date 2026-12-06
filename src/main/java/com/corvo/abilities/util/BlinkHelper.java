package com.corvo.abilities.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StainedGlassPaneBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;

public class BlinkHelper {
    public static final double MAX_DISTANCE = 50.0;

    public record BlinkTarget(Vec3 position, boolean isLedgeVault, boolean isSafe, boolean passedThroughGrate) {}

    public static boolean isPassThroughGrate(BlockState state) {
        if (state.is(Blocks.IRON_BARS)) return true;
        if (state.getBlock() instanceof IronBarsBlock
                && !state.is(Blocks.GLASS_PANE)
                && !(state.getBlock() instanceof StainedGlassPaneBlock)) {
            return true;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id != null) {
            String path = id.getPath();
            if (path.contains("iron_bars") || path.endsWith("_bars") || path.contains("grate")) {
                return true;
            }
        }
        return false;
    }

    public static BlinkTarget findTarget(Level level, Player player) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 endPos = eyePos.add(lookVec.scale(MAX_DISTANCE));

        // Итеративный луч: проходит насквозь через железные решётки
        Vec3 currentStart = eyePos;
        BlockHitResult hit = null;
        boolean passedGrate = false;

        for (int attempt = 0; attempt < 28; attempt++) {
            if (currentStart.distanceToSqr(eyePos) >= MAX_DISTANCE * MAX_DISTANCE - 0.1) {
                hit = null;
                break;
            }

            ClipContext clipContext = new ClipContext(
                    currentStart,
                    endPos,
                    ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE,
                    player
            );
            BlockHitResult stepHit = level.clip(clipContext);

            if (stepHit.getType() != HitResult.Type.BLOCK) {
                hit = stepHit;
                break;
            }

            BlockPos hitPos = stepHit.getBlockPos();
            BlockState hitState = level.getBlockState(hitPos);
            if (isPassThroughGrate(hitState)) {
                passedGrate = true;
                // Продвигаем старт луча сразу за блок решётки
                Vec3 nextStart = stepHit.getLocation().add(lookVec.scale(0.08));
                int guard = 0;
                while (BlockPos.containing(nextStart).equals(hitPos) && guard++ < 14) {
                    nextStart = nextStart.add(lookVec.scale(0.14));
                }
                currentStart = nextStart;
                continue;
            }

            hit = stepHit;
            break;
        }

        Vec3 candidate;
        boolean ledgeVault = false;

        if (hit != null && hit.getType() == HitResult.Type.BLOCK) {
            Vec3 hitLoc = hit.getLocation();
            Direction face = hit.getDirection();
            BlockPos hitBlockPos = hit.getBlockPos();
            BlockState hitState = level.getBlockState(hitBlockPos);
            VoxelShape shape = hitState.getCollisionShape(level, hitBlockPos);

            double minY = shape.isEmpty() ? hitBlockPos.getY() : hitBlockPos.getY() + shape.min(Direction.Axis.Y);
            double maxY = shape.isEmpty() ? hitBlockPos.getY() + 1.0 : hitBlockPos.getY() + shape.max(Direction.Axis.Y);
            double blockHeight = Math.max(0.1, maxY - minY);

            boolean isSlabOrStair = hitState.getBlock() instanceof SlabBlock
                    || hitState.getBlock() instanceof StairBlock;

            if (face == Direction.UP) {
                // Удобное приземление на верхнюю грань полублоков, ступенек и обычных блоков
                Vec3 directTop = new Vec3(hitLoc.x, maxY + 0.02, hitLoc.z);
                if (isPositionSafe(level, player, directTop)) {
                    return new BlinkTarget(directTop, isSlabOrStair, true, passedGrate);
                }
                Vec3 centeredTop = new Vec3(hitBlockPos.getX() + 0.5, maxY + 0.02, hitBlockPos.getZ() + 0.5);
                if (isPositionSafe(level, player, centeredTop)) {
                    return new BlinkTarget(centeredTop, true, true, passedGrate);
                }
                candidate = directTop;
            } else if (face.getAxis().isHorizontal()) {
                double relY = (hitLoc.y - minY) / blockHeight;

                // Упрощённый захват полублоков, ступенек и верхних краёв обычных блоков (верхние 65% блока)
                if (isSlabOrStair || relY >= 0.35) {
                    Vec3 centeredVault = new Vec3(hitBlockPos.getX() + 0.5, maxY + 0.02, hitBlockPos.getZ() + 0.5);
                    if (isPositionSafe(level, player, centeredVault)) {
                        return new BlinkTarget(centeredVault, true, true, passedGrate);
                    }
                    // Если центр занят — пробуем встать ближе к краю, в который целились
                    double insetX = hitLoc.x - face.getStepX() * 0.30;
                    double insetZ = hitLoc.z - face.getStepZ() * 0.30;
                    Vec3 edgeVault = new Vec3(insetX, maxY + 0.02, insetZ);
                    if (isPositionSafe(level, player, edgeVault)) {
                        return new BlinkTarget(edgeVault, true, true, passedGrate);
                    }
                }

                // Иначе — позиция перед стеной с мягкой привязкой к полу или полублоку под ногами
                double halfW = player.getBbWidth() * 0.5 + 0.16;
                candidate = hitLoc.add(face.getStepX() * halfW, 0.04, face.getStepZ() * halfW);
                candidate = snapToNearbyFloor(level, player, candidate);
            } else {
                // Потолок (Direction.DOWN)
                candidate = hitLoc.add(0, -player.getBbHeight() - 0.12, 0);
            }
        } else {
            candidate = snapToNearbyFloor(level, player, endPos);
        }

        // Проверка анти-застревания в стенах и потолке
        Vec3 safePos = findNearestSafePosition(level, player, candidate, eyePos);
        if (safePos != null) {
            return new BlinkTarget(safePos, ledgeVault, true, passedGrate);
        }

        return new BlinkTarget(player.position(), false, false, passedGrate);
    }

    /**
     * Если точка телепортации чуть выше пола или полублока (в пределах 0.85 блока),
     * аккуратно опускает маркер на точную поверхность блока/полублока.
     */
    private static Vec3 snapToNearbyFloor(Level level, Player player, Vec3 pos) {
        ClipContext downClip = new ClipContext(
                pos.add(0, 0.15, 0),
                pos.add(0, -0.85, 0),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        );
        BlockHitResult floorHit = level.clip(downClip);
        if (floorHit.getType() == HitResult.Type.BLOCK && floorHit.getDirection() == Direction.UP) {
            BlockPos bp = floorHit.getBlockPos();
            BlockState st = level.getBlockState(bp);
            if (!isPassThroughGrate(st)) {
                VoxelShape shape = st.getCollisionShape(level, bp);
                double topY = shape.isEmpty() ? bp.getY() + 1.0 : bp.getY() + shape.max(Direction.Axis.Y);
                Vec3 snapped = new Vec3(pos.x, topY + 0.02, pos.z);
                if (isPositionSafe(level, player, snapped)) {
                    return snapped;
                }
            }
        }
        return pos;
    }

    public static boolean isPositionSafe(Level level, Player player, Vec3 pos) {
        EntityDimensions dims = player.getDimensions(player.getPose());
        AABB box = dims.makeBoundingBox(pos).deflate(0.02);
        return level.noCollision(player, box);
    }

    private static Vec3 findNearestSafePosition(Level level, Player player, Vec3 candidate, Vec3 eyePos) {
        if (isPositionSafe(level, player, candidate)) {
            return candidate;
        }

        double[] yOffsets = {0.52, 1.02, -0.5, -1.0, -player.getBbHeight(), 1.52};
        for (double dy : yOffsets) {
            Vec3 test = candidate.add(0, dy, 0);
            if (isPositionSafe(level, player, test)) {
                return test;
            }
        }

        Vec3 dirToEye = eyePos.subtract(candidate);
        double dist = dirToEye.length();
        if (dist > 0.2) {
            Vec3 unitBack = dirToEye.scale(1.0 / dist);
            for (double step = 0.4; step <= Math.min(dist, 4.0); step += 0.4) {
                Vec3 backPos = candidate.add(unitBack.scale(step));
                if (isPositionSafe(level, player, backPos)) {
                    return backPos;
                }
                Vec3 backDown = backPos.add(0, -0.8, 0);
                if (isPositionSafe(level, player, backDown)) {
                    return backDown;
                }
            }
        }

        return null;
    }
}
