package io.github.suhass3106.civilizations.client.show;

import io.github.suhass3106.civilizations.block.MovingPart;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import io.github.suhass3106.civilizations.construction.PartShape;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;

public final class PartMesh {
	public static final int FLOATS_PER_VERTEX = 8;
	private static final long SEED = 42L;
	private static final float HALF = 0.5F;
	private static final Map<MovingPart, float[]> MESHES = new EnumMap<>(MovingPart.class);
	private static BlockStateModelSet builtFrom;

	private PartMesh() {
	}

	public static float[] of(MovingPart part) {
		BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		if (models != builtFrom) {
			MESHES.clear();
			builtFrom = models;
		}
		return MESHES.computeIfAbsent(part, key -> build(PartShape.of(key), models));
	}

	public static int faces(MovingPart part) {
		return of(part).length / FLOATS_PER_VERTEX / BakedQuad.VERTEX_COUNT
			+ part.limbs().stream().mapToInt(limb -> faces(limb.part())).sum();
	}

	private static float[] build(PartShape shape, BlockStateModelSet models) {
		Map<BlockPos, BlockState> states = new HashMap<>();
		shape.all().forEach(cell -> BlockStrings.parse(cell.block()).ifPresent(state -> states.put(cell.place(), state)));
		RandomSource random = RandomSource.create(SEED);
		List<BlockStateModelPart> parts = new ArrayList<>();
		List<Float> out = new ArrayList<>();
		states.forEach((place, state) -> {
			parts.clear();
			random.setSeed(SEED);
			models.get(state).collectParts(random, parts);
			for (BlockStateModelPart part : parts) {
				addQuads(out, shape, place, part.getQuads(null));
				for (Direction direction : Direction.values()) {
					BlockState neighbour = states.get(place.relative(direction));
					if (neighbour == null || !neighbour.isSolidRender()) {
						addQuads(out, shape, place, part.getQuads(direction));
					}
				}
			}
		});
		float[] mesh = new float[out.size()];
		for (int i = 0; i < mesh.length; i++) {
			mesh[i] = out.get(i);
		}
		return mesh;
	}

	private static void addQuads(List<Float> out, PartShape shape, BlockPos place, List<BakedQuad> quads) {
		for (BakedQuad quad : quads) {
			var normal = quad.direction().getUnitVec3i();
			for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
				Vector3fc position = quad.position(i);
				long uv = quad.packedUV(i);
				out.add((place.getX() + position.x() - HALF) * shape.scale() + (float) shape.offset().x);
				out.add((place.getY() + position.y() - HALF) * shape.scale() + (float) shape.offset().y);
				out.add((place.getZ() + position.z() - HALF) * shape.scale() + (float) shape.offset().z);
				out.add(UVPair.unpackU(uv));
				out.add(UVPair.unpackV(uv));
				out.add((float) normal.getX());
				out.add((float) normal.getY());
				out.add((float) normal.getZ());
			}
		}
	}
}
