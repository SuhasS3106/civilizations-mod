package io.github.suhass3106.civilizations.block;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RailSignalBlock extends HorizontalDirectionalBlock {
	public static final EnumProperty<Look> LOOK = EnumProperty.create("look", Look.class);
	private static final MapCodec<RailSignalBlock> CODEC = simpleCodec(RailSignalBlock::new);
	private static final VoxelShape POST = Block.box(6, 0, 6, 10, 16, 10);
	private static final int LAMP_LIGHT = 7;

	public enum Look implements StringRepresentable {
		POST,
		RED,
		GREEN;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public RailSignalBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOOK, Look.POST));
	}

	static int light(BlockState state) {
		return state.getValue(LOOK) == Look.POST ? 0 : LAMP_LIGHT;
	}

	@Override
	protected MapCodec<RailSignalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LOOK);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return POST;
	}
}
