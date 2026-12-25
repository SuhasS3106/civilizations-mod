package io.github.suhass3106.civilizations.block;

import com.mojang.serialization.MapCodec;
import io.github.suhass3106.civilizations.military.siege.GateKeeper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GateBlock extends BaseEntityBlock {
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	public static final BooleanProperty CORNER = BooleanProperty.create("corner");
	public static final BooleanProperty LOW = BooleanProperty.create("low");
	private static final MapCodec<GateBlock> CODEC = simpleCodec(GateBlock::new);
	private static final VoxelShape CLOSED_X = Block.box(0, 0, 6, 16, 16, 10);
	private static final VoxelShape CLOSED_Z = Block.box(6, 0, 0, 10, 16, 16);
	private static final VoxelShape SILL_X = Block.box(0, 0, 6, 16, 1, 10);
	private static final VoxelShape SILL_Z = Block.box(6, 0, 0, 10, 1, 16);

	public GateBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(OPEN, false)
			.setValue(CORNER, false).setValue(LOW, false));
	}

	@Override
	protected MapCodec<GateBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS, OPEN, CORNER, LOW);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
		if (!state.getValue(OPEN)) {
			return alongX ? CLOSED_X : CLOSED_Z;
		}
		if (!state.getValue(LOW)) {
			return Shapes.empty();
		}
		return alongX ? SILL_X : SILL_Z;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(OPEN) ? Shapes.empty() : getShape(state, level, pos, context);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return true;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
			BlockHitResult hit) {
		if (player instanceof ServerPlayer visitor) {
			return GateKeeper.use(visitor, pos) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return state.getValue(CORNER) ? new GateBlockEntity(pos, state) : null;
	}

	@Override
	public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
			BlockEntityType<T> type) {
		return level.isClientSide()
			? createTickerHelper(type, GateBlockEntity.TYPE, (where, pos, now, gate) -> gate.animate(now)) : null;
	}
}
