package com.chocoboy.create_henry.content.blocks.kinetics.transmission.redstone_divider;

import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.AbstractEncasedShaftBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.ticks.TickPriority;
import com.chocoboy.create_henry.registry.HenryBlockEntityTypes;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@SuppressWarnings({"deprecation", "all"})
public class RedstoneDividerBlock extends AbstractEncasedShaftBlock implements IBE<RedstoneDividerBlockEntity> {
    public static final IntegerProperty POWER = BlockStateProperties.POWER;

    public RedstoneDividerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWER, 0));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : setNewPower(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    public void neighborChanged(BlockState pState, Level pLevel, BlockPos pPos, Block pBlock, BlockPos pFromPos, boolean pIsMoving) {
        super.neighborChanged(pState, pLevel, pPos, pBlock, pFromPos, pIsMoving);
        if (pLevel.isClientSide)
            return;

        BlockState newState = setNewPower(pState, pLevel, pPos);
        if (newState == pState)
            return;

        detachKinetics(pLevel, pPos, true);
        pLevel.setBlock(pPos, newState, 2);
    }

    protected BlockState setNewPower(BlockState pState, Level pLevel, BlockPos pPos) {
        return pState.setValue(POWER, pLevel.getBestNeighborSignal(pPos));
    }


    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) {
        return state.getValue(POWER);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
        super.createBlockStateDefinition(builder);
    }

    @Override
    public Class<RedstoneDividerBlockEntity> getBlockEntityClass() {
        return RedstoneDividerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends RedstoneDividerBlockEntity> getBlockEntityType() {
        return HenryBlockEntityTypes.REDSTONE_DIVIDER.get();
    }

    public void detachKinetics(Level worldIn, BlockPos pos, boolean reAttachNextTick) {
        BlockEntity be = worldIn.getBlockEntity(pos);
        if (be == null || !(be instanceof KineticBlockEntity))
            return;
        RotationPropagator.handleRemoved(worldIn, pos, (KineticBlockEntity) be);

        // Re-attach next tick
        if (reAttachNextTick)
            worldIn.scheduleTick(pos, this, 0, TickPriority.EXTREMELY_HIGH);
    }

    @Override
    public void tick(BlockState state, ServerLevel worldIn, BlockPos pos, RandomSource random) {
        BlockEntity be = worldIn.getBlockEntity(pos);
        if (be == null || !(be instanceof KineticBlockEntity))
            return;
        KineticBlockEntity kte = (KineticBlockEntity) be;
        RotationPropagator.handleAdded(worldIn, pos, kte);
    }
}
