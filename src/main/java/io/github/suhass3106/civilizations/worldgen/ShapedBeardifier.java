package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.GroundShape;
import java.util.Optional;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.DensityFunctions;

public final class ShapedBeardifier implements DensityFunctions.BeardifierOrMarker {
	private static final int CHUNK = 16;

	private final DensityFunctions.BeardifierOrMarker structures;
	private final GroundShape shape;
	private final ChunkPos chunk;
	private final Optional<GroundShape.Column>[] columns;

	@SuppressWarnings("unchecked")
	public ShapedBeardifier(DensityFunctions.BeardifierOrMarker structures, GroundShape shape, ChunkPos chunk) {
		this.structures = structures;
		this.shape = shape;
		this.chunk = chunk;
		this.columns = new Optional[CHUNK * CHUNK];
	}

	public Optional<GroundShape.Column> column(int x, int z) {
		int inChunkX = x - chunk.getMinBlockX();
		int inChunkZ = z - chunk.getMinBlockZ();
		if (inChunkX < 0 || inChunkX >= CHUNK || inChunkZ < 0 || inChunkZ >= CHUNK) {
			return shape.at(x, z);
		}
		int index = inChunkX * CHUNK + inChunkZ;
		if (columns[index] == null) {
			columns[index] = shape.at(x, z);
		}
		return columns[index];
	}

	@Override
	public double compute(FunctionContext context) {
		double natural = structures.compute(context);
		Optional<GroundShape.Column> column = column(context.blockX(), context.blockZ());
		return column.isEmpty() ? natural : natural + GroundShape.density(column.get(), context.blockY());
	}

	@Override
	public double minValue() {
		return structures.minValue() - GroundShape.STRENGTH;
	}

	@Override
	public double maxValue() {
		return structures.maxValue() + GroundShape.STRENGTH;
	}
}
