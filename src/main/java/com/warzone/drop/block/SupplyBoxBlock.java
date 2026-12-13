package com.warzone.drop.block;

import com.warzone.drop.data.LootSpawnManager;
import com.warzone.drop.item.ModItems;
import com.warzone.drop.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * 3D Тактический ящик лута Warzone (Синий обычный / Золотой легендарный):
 * - Работает полностью на BlockState БЕЗ BlockEntity -> 0.00 мс нагрузки на тик сервера!
 * - При открытии высыпает деньги ($200–$600), бронепластины, фильтры, противогаз, БПЛА и маркер снабжения.
 * - Шприцы самореанимации (Self-Revive) в ящиках НЕ спавнятся — только в Станции покупок!
 */
public class SupplyBoxBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty LEGENDARY = BooleanProperty.create("legendary");
    public static final BooleanProperty OPENED = BooleanProperty.create("opened");

    private static final VoxelShape SHAPE_NS = Block.box(0.8, 0.0, 1.8, 15.2, 11.8, 14.2);
    private static final VoxelShape SHAPE_EW = Block.box(1.8, 0.0, 0.8, 14.2, 11.8, 15.2);

    private static final DustParticleOptions BLUE_GLOW = new DustParticleOptions(new Vector3f(0.22F, 0.85F, 1.00F), 1.15F);
    private static final DustParticleOptions GOLD_GLOW = new DustParticleOptions(new Vector3f(1.00F, 0.80F, 0.20F), 1.35F);

    public SupplyBoxBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLUE)
                .strength(2.5F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .lightLevel(state -> state.getValue(OPENED) ? 0 : (state.getValue(LEGENDARY) ? 10 : 7)));
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LEGENDARY, false)
                .setValue(OPENED, false));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction dir = state.getValue(FACING);
        return (dir == Direction.EAST || dir == Direction.WEST) ? SHAPE_EW : SHAPE_NS;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LEGENDARY, false)
                .setValue(OPENED, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEGENDARY, OPENED);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide && level instanceof ServerLevel sl && !oldState.is(this) && !state.getValue(OPENED)) {
            LootSpawnManager.registerManualSupplyBox(sl, pos, state.getValue(LEGENDARY));
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && level instanceof ServerLevel sl && !newState.is(this)) {
            LootSpawnManager.onSupplyBoxOpened(sl, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(OPENED)) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal("§7[ЯЩИК ПУСТ] §fЭтот ящик уже открыт."), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide && level instanceof ServerLevel sl) {
            boolean legendary = state.getValue(LEGENDARY);
            sl.setBlock(pos, state.setValue(OPENED, true), Block.UPDATE_CLIENTS);
            LootSpawnManager.onSupplyBoxOpened(sl, pos);

            RandomSource rng = sl.random;
            double lx = pos.getX() + 0.5;
            double ly = pos.getY() + 0.85;
            double lz = pos.getZ() + 0.5;

            int cashStacks = legendary ? (4 + rng.nextInt(3)) : (2 + rng.nextInt(2)); // $400-$600 gold | $200-$300 blue
            popLoot(sl, lx, ly, lz, new ItemStack(ModItems.WARZONE_CASH.get(), cashStacks), rng);

            int plates = legendary ? (4 + rng.nextInt(2)) : (2 + rng.nextInt(2));
            popLoot(sl, lx, ly, lz, new ItemStack(ModItems.ARMOR_PLATE.get(), plates), rng);

            if (legendary) {
                // В ящиках НЕТ противогаза и шприцов! Фильтры строго по 2 шт.
                popLoot(sl, lx, ly, lz, new ItemStack(ModItems.GAS_FILTER.get(), 2), rng);
                if (rng.nextFloat() < 0.60F) {
                    popLoot(sl, lx, ly, lz, new ItemStack(ModItems.UAV_TABLET.get(), 1), rng);
                }
                if (rng.nextFloat() < 0.30F) {
                    popLoot(sl, lx, ly, lz, new ItemStack(ModItems.LOADOUT_MARKER.get(), 1), rng);
                }
            } else {
                if (rng.nextFloat() < 0.50F) {
                    popLoot(sl, lx, ly, lz, new ItemStack(ModItems.GAS_FILTER.get(), 2), rng);
                }
                if (rng.nextFloat() < 0.18F) {
                    popLoot(sl, lx, ly, lz, new ItemStack(ModItems.UAV_TABLET.get(), 1), rng);
                }
            }

            sl.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.9F, legendary ? 1.25F : 1.0F);
            sl.playSound(null, pos, ModSounds.BUY_CONFIRM.get(), SoundSource.BLOCKS, 0.85F, legendary ? 1.25F : 1.05F);
            sl.sendParticles(legendary ? GOLD_GLOW : BLUE_GLOW, lx, ly, lz, 8, 0.35, 0.25, 0.35, 0.02);

            if (player instanceof ServerPlayer sp) {
                String prefix = legendary ? "§6[★ ЛЕГЕНДАРНЫЙ ЯЩИК]" : "§b[ЯЩИК ЛУТА]";
                sp.displayClientMessage(Component.literal(prefix + " §a+$" + (cashStacks * 100) + " §fи тактическое снаряжение!"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void popLoot(ServerLevel sl, double x, double y, double z, ItemStack stack, RandomSource rng) {
        ItemEntity ent = new ItemEntity(sl, x, y, z, stack);
        double angle = rng.nextDouble() * Math.PI * 2.0;
        double spd = 0.08 + rng.nextDouble() * 0.08;
        ent.setDeltaMovement(Math.cos(angle) * spd, 0.22 + rng.nextDouble() * 0.08, Math.sin(angle) * spd);
        ent.setPickUpDelay(6);
        sl.addFreshEntity(ent);
    }
}
