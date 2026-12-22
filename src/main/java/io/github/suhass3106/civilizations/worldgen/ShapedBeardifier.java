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
	private final Optional<GroundShape.Fill>[] fills;

	@SuppressWarnings("unchecked")
	public ShapedBeardifier(DensityFunctions.BeardifierOrMarker structures, GroundShape shape, ChunkPos chunk) {
		this.structures = structures;
		this.shape = shape;
		this.chunk = chunk;
		this.fills = new Optional[CHUNK * CHUNK];
	}

	public Optional<GroundShape.Column> column(int x, int z) {
		int inChunkX = x - chunk.getMinBlockX();
		int inChunkZ = z - chunk.getMinBlockZ();
		if (!isInChunk(inChunkX, inChunkZ)) {
			return shape.at(x, z);
		}
		return fill(inChunkX, inChunkZ).map(GroundShape.Fill::column);
	}

	private Optional<GroundShape.Fill> fill(int inChunkX, int inChunkZ) {
		int index = inChunkX * CHUNK + inChunkZ;
		if (fills[index] == null) {
			fills[index] = shape.fill(chunk.getMinBlockX() + inChunkX, chunk.getMinBlockZ() + inChunkZ);
		}
		return fills[index];
	}

	private static boolean isInChunk(int inChunkX, int inChunkZ) {
		return inChunkX >= 0 && inChunkX < CHUNK && inChunkZ >= 0 && inChunkZ < CHUNK;
	}

	@Override
	public double compute(FunctionContext context) {
		double natural = structures.compute(context);
		int inChunkX = context.blockX() - chunk.getMinBlockX();
		int inChunkZ = context.blockZ() - chunk.getMinBlockZ();
		Optional<GroundShape.Fill> fill = isInChunk(inChunkX, inChunkZ) ? fill(inChunkX, inChunkZ)
			: shape.fill(context.blockX(), context.blockZ());
		return fill.isEmpty() ? natural : natural + fill.get().density(context.blockY());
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
