package com.warzone.drop.block;

import com.warzone.drop.client.ClientDropHelper;
import com.warzone.drop.data.LootSpawnManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * 3D Станция покупок (высота 1.5 блока): полевой стол с военным ноутбуком и военным ящиком рядом.
 */
public class BuyStationBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE_NORTH = makeRotatedShape(0);
    private static final VoxelShape SHAPE_EAST  = makeRotatedShape(1);
    private static final VoxelShape SHAPE_SOUTH = makeRotatedShape(2);
    private static final VoxelShape SHAPE_WEST  = makeRotatedShape(3);

    private static VoxelShape makeRotatedShape(int rot90) {
        return Shapes.or(
                rotBox(0.4, 0.0, 1.1, 16.0, 13.8, 14.6, rot90),
                rotBox(1.4, 13.8, 3.0, 9.5, 24.0, 13.5, rot90)
        );
    }

    private static VoxelShape rotBox(double x1, double y1, double z1, double x2, double y2, double z2, int rot90) {
        return switch (rot90) {
            case 1 -> Block.box(16.0 - z2, y1, x1, 16.0 - z1, y2, x2);
            case 2 -> Block.box(16.0 - x2, y1, 16.0 - z2, 16.0 - x1, y2, 16.0 - z1);
            case 3 -> Block.box(z1, y1, 16.0 - x2, z2, y2, 16.0 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    public BuyStationBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .strength(3.0F, 6.0F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .lightLevel(state -> 8));
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide && level instanceof ServerLevel sl && !oldState.is(this)) {
            LootSpawnManager.registerManualBuyStation(sl, pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && level instanceof ServerLevel sl && !newState.is(this)) {
            LootSpawnManager.unregisterBuyStation(sl, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientDropHelper.openBuyScreen());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
