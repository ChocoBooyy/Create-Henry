package com.chocoboy.create_henry.content.blocks.kinetics.furnace_engine;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.flywheel.FlywheelBlock;
import com.simibubi.create.foundation.advancement.AdvancementBehaviour;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import org.jetbrains.annotations.NotNull;
import com.chocoboy.create_henry.registry.HenryBlockEntityTypes;
import com.chocoboy.create_henry.registry.HenryBlocks;

import java.util.function.Predicate;
import java.util.stream.Stream;

@SuppressWarnings({"all"})
public class FurnaceEngineBlock extends FaceAttachedHorizontalDirectionalBlock implements SimpleWaterloggedBlock, IWrenchable, IBE<FurnaceEngineBlockEntity> {

    private static final int placementHelperId = PlacementHelpers.register(
            new FurnaceEngineBlock.PlacementHelper()
    );

    public FurnaceEngineBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(
                this.stateDefinition.any()
                        .setValue(FACE, AttachFace.FLOOR)
                        .setValue(FACING, Direction.NORTH)
                        .setValue(BlockStateProperties.WATERLOGGED, false)
        );

    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        return canAttach(pLevel, pPos,
                getConnectedDirection(pState).getOpposite()) &&
                isValidPosition(pLevel,pPos.relative(getConnectedDirection(pState).getOpposite()),getConnectedDirection(pState));
    }

    public static boolean canAttach(LevelReader pReader, BlockPos pPos, Direction pDirection) {
        BlockPos blockpos = pPos.relative(pDirection);
        return pReader.getBlockState(blockpos).getBlock() instanceof AbstractFurnaceBlock;
    }

    public static boolean isValidPosition(LevelReader world, BlockPos pos, Direction facing) {
        for (Direction otherFacing : Iterate.directions) {
            if (otherFacing != facing) {
                BlockPos otherPos = pos.relative(otherFacing);
                BlockState otherState = world.getBlockState(otherPos);
                if (otherState.getBlock() instanceof FurnaceEngineBlock)
                    return false;
            }
        }
        return true;
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder.add(FACE, FACING, BlockStateProperties.WATERLOGGED));
    }

    public @NotNull FluidState getFluidState(BlockState state) {
        return state.getValue(BlockStateProperties.WATERLOGGED) ? Fluids.WATER.getSource(false) : Fluids.EMPTY.defaultFluidState();
    }

    @Override
    public @NotNull InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand,
                                          BlockHitResult ray) {
        ItemStack heldItem = player.getItemInHand(hand);

        IPlacementHelper placementHelper = PlacementHelpers.get(placementHelperId);
        if (placementHelper.matchesItem(heldItem))
            return placementHelper.getOffset(player, world, state, pos, ray)
                    .placeInWorld(world, (BlockItem) heldItem.getItem(), player, hand, ray);
        return InteractionResult.PASS;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(BlockStateProperties.WATERLOGGED))
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        AdvancementBehaviour.setPlacedBy(level, pos, placer);
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        FluidState ifluidstate = level.getFluidState(pos);
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(BlockStateProperties.WATERLOGGED, ifluidstate.getType() == Fluids.WATER);
    }

    public static void registerInteractionHandler() {
        UseBlockCallback.EVENT.register(FurnaceEngineBlock::usingFurnaceEngineOnFurnacePreventsGUI);
    }

    private static InteractionResult usingFurnaceEngineOnFurnacePreventsGUI(Player player, Level level,
                                                                           InteractionHand hand, BlockHitResult ray) {
        if (player.isSpectator())
            return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof BlockItem blockItem))
            return InteractionResult.PASS;
        if (blockItem.getBlock() != HenryBlocks.FURNACE_ENGINE.get())
            return InteractionResult.PASS;
        BlockState state = level.getBlockState(ray.getBlockPos());
        if (!(state.getBlock() instanceof AbstractFurnaceBlock))
            return InteractionResult.PASS;
        // Deny the furnace GUI and place the engine instead, mirroring the Forge setUseBlock(DENY) behaviour.
        // The callback fires on both sides, so the placement runs server-side only; the client just reports
        // success to swing the arm and suppress the furnace screen.
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        return stack.useOn(new UseOnContext(player, hand, ray));
    }

    @Override
    public boolean isPathfindable(BlockState pState, BlockGetter pLevel, BlockPos pPos, PathComputationType pType) {
        return false;
    }

    public static Direction getFacing(BlockState sideState) {
        return getConnectedDirection(sideState);
    }

    public static BlockPos getFlywheelPos(BlockState sideState, BlockPos pos) {
        return pos.relative(getConnectedDirection(sideState), 2);
    }

    public static boolean isFlywheelValid(BlockState state, BlockState shaft) {
        return (AllBlocks.FLYWHEEL.has(shaft) || HenryBlocks.POWERED_FLYWHEEL.has(shaft)) && shaft.getValue(RotatedPillarKineticBlock.AXIS) != getFacing(state).getAxis();
    }

    @Override
    public Class<FurnaceEngineBlockEntity> getBlockEntityClass() {
        return FurnaceEngineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FurnaceEngineBlockEntity> getBlockEntityType() {
        return HenryBlockEntityTypes.FURNACE_ENGINE.get();
    }

    // FLOOR attachment, facing Z-axis (north/south)
    private static final VoxelShape UP_Z = Stream.of(
            Block.box(1.5, 3, 3, 14.5, 14, 13),       // Main body
            Block.box(0, 6, 5, 1.5, 12, 11),          // Left boxe
            Block.box(-1, -5, -1, 17, 3, 17),         // Support brace
            Block.box(14.5, 6, 5, 16, 12, 11)         // Right boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // FLOOR attachment, facing X-axis (east/west)
    private static final VoxelShape UP_X = Stream.of(
            Block.box(  3,  3,  1.5,  13, 14, 14.5),  // Main body
            Block.box(  5,  6, 14.5,  11, 12,   16),  // Left boxe
            Block.box( -1, -5,  -1,  17,  3,   17),   // Support brace
            Block.box(  5,  6,   0,  11, 12,  1.5)    // Right boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // CEILING attachment, facing Z-axis (north/south)
    private static final VoxelShape DOWN_Z = Stream.of(
            Block.box( 1.5, 2,  3,   14.5, 13, 13),   // Main body
            Block.box(   0, 4,  5,    1.5, 10, 11),   // Right boxe
            Block.box(  -1,13, -1,   17,  21, 17),    // Support brace
            Block.box(14.5, 4,  5,   16,  10, 11)     // Left boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // CEILING attachment, facing X-axis (east/west)
    private static final VoxelShape DOWN_X = Stream.of(
            Block.box(  3,  2,  1.5,  13, 13, 14.5),    // Main body
            Block.box(  5,  4, 14.5,  11, 10, 16),      // Left boxe
            Block.box( -1, 13,   -1,  17, 21, 17),      // Back support
            Block.box(  5,  4,   0,  11, 10,  1.5)      // Right boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // WALL attachment, facing NORTH
    private static final VoxelShape WALL_NORTH = Stream.of(
            Block.box(1.5, 3, 2, 14.5, 13, 13),     // Main body
            Block.box(0, 5, 4, 1.5, 11, 10),        // Left boxe
            Block.box(-1, -1, 13, 17, 17, 21),      // Back support
            Block.box(14.5, 5, 4, 16, 11, 10)       // Right boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // WALL attachment, facing SOUTH
    private static final VoxelShape WALL_SOUTH = Stream.of(
            Block.box(  1.5, 3,   3,   14.5, 13, 14),   // Main body
            Block.box( 14.5, 5,   6,   16,   11, 12),   // Left boxe
            Block.box(  -1, -1, -5,   17,   17,  3),    // Back support
            Block.box(    0, 5,   6,    1.5, 11, 12)    // Right boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // WALL attachment, facing EAST
    private static final VoxelShape WALL_EAST = Stream.of(
            Block.box(3, 3, 1.5, 14, 13, 14.5),       // Main body
            Block.box(6, 5, 0, 12, 11, 1.5),          // Left boxe
            Block.box(-5, -1, -1, 3, 17, 17),         // Back support
            Block.box(6, 5, 14.5, 12, 11, 16)         // Right boxe
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    // WALL attachment, facing WEST
    private static final VoxelShape WALL_WEST = Stream.of(
            Block.box(2,  3,  1.5, 13, 13, 14.5),   // Main body
            Block.box(4,  5, 14.5, 10, 11, 16),     // Left box
            Block.box(13, -1,  -1, 21, 17, 17),     // Back support
            Block.box(4,  5,   0, 10, 11,  1.5)     // Right box
    ).reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        // Determine attachment face (ceiling, floor, or wall) and block facing direction
        AttachFace face = pState.getValue(FACE);
        Direction direction = pState.getValue(FACING);

        // Return the matching shape based on attachment + facing
        return face == AttachFace.CEILING
                ? (direction.getAxis() == Direction.Axis.X ? DOWN_X : DOWN_Z)
                : face == AttachFace.FLOOR
                ? (direction.getAxis() == Direction.Axis.X ? UP_X   : UP_Z)
                : direction == Direction.NORTH ? WALL_NORTH
                : direction == Direction.SOUTH ? WALL_SOUTH
                : direction == Direction.EAST  ? WALL_EAST
                : WALL_WEST;
    }

    @Override
    public void onPlace(BlockState pState, Level pLevel, BlockPos pPos, BlockState pOldState, boolean pIsMoving) {
        BlockPos shaftPos = getFlywheelPos(pState, pPos);
        BlockState shaftState = pLevel.getBlockState(shaftPos);
        if (isFlywheelValid(pState, shaftState))
            pLevel.setBlock(shaftPos, PoweredFlywheelBlock.getEquivalent(shaftState,shaftState.getValue(RotatedPillarKineticBlock.AXIS)), 3);
    }

    @MethodsReturnNonnullByDefault
    private static class PlacementHelper implements IPlacementHelper {
        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return AllBlocks.FLYWHEEL::isIn;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return s -> s.getBlock() instanceof FurnaceEngineBlock;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
                                         BlockHitResult ray) {
            BlockPos shaftPos = FurnaceEngineBlock.getFlywheelPos(state, pos);
            BlockState shaft = AllBlocks.FLYWHEEL.getDefaultState();
            for (Direction direction : Direction.orderedByNearest(player)) {
                shaft = shaft.setValue(FlywheelBlock.AXIS, direction.getAxis());
                if (isFlywheelValid(state, shaft))
                    break;
            }

            BlockState newState = world.getBlockState(shaftPos);
            if (!newState.canBeReplaced())
                return PlacementOffset.fail();

            Direction.Axis axis = shaft.getValue(FlywheelBlock.AXIS);
            return PlacementOffset.success(shaftPos,
                    s -> BlockHelper.copyProperties(s, HenryBlocks.POWERED_FLYWHEEL.getDefaultState())
                            .setValue(PoweredFlywheelBlock.AXIS, axis));
        }
    }
}
