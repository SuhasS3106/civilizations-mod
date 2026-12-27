package io.github.suhass3106.civilizations.client.placement;

import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.MovingPart;
import io.github.suhass3106.civilizations.block.MovingPartBlock;
import io.github.suhass3106.civilizations.client.show.PartMesh;
import io.github.suhass3106.civilizations.construction.MovingParts;
import io.github.suhass3106.civilizations.construction.TemplateTransform;
import io.github.suhass3106.civilizations.network.CivPayloads.PlacementStart;
import io.github.suhass3106.civilizations.network.CivPayloads.TemplateBlock;
import java.util.ArrayList;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

final class GhostMesh {
	static final int FLOATS_PER_VERTEX = 8;
	private static final long SEED = 42L;
	private static final float FACE_OFFSET = 0.003F;
	private static final float MIDDLE = 0.5F;

	private PlacementStart start;
	private int rotation = -1;
	private float[] vertices = new float[0];

	float[] vertices(PlacementStart forStart, int forRotation) {
		if (forStart != start || forRotation != rotation) {
			vertices = build(forStart, forRotation);
			start = forStart;
			rotation = forRotation;
		}
		return vertices;
	}

	private static float[] build(PlacementStart start, int rotation) {
		Map<BlockPos, BlockState> states = new HashMap<>();
		for (TemplateBlock block : start.blocks()) {
			states.put(TemplateTransform.rotate(block.pos(), rotation),
				TemplateTransform.rotate(Block.stateById(block.stateId()), rotation));
		}
		BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
		RandomSource random = RandomSource.create(SEED);
		List<BlockStateModelPart> parts = new ArrayList<>();
		List<Float> out = new ArrayList<>();
		for (Map.Entry<BlockPos, BlockState> entry : states.entrySet()) {
			if (entry.getValue().is(CivBlocks.MOVING_PART)) {
				addPart(out, entry.getKey(), entry.getValue());
				continue;
			}
			parts.clear();
			random.setSeed(SEED);
			models.get(entry.getValue()).collectParts(random, parts);
			for (BlockStateModelPart part : parts) {
				addQuads(out, entry.getKey(), part.getQuads(null));
				for (Direction direction : Direction.values()) {
					BlockState neighbour = states.get(entry.getKey().relative(direction));
					if (neighbour == null || !neighbour.isSolidRender()) {
						addQuads(out, entry.getKey(), part.getQuads(direction));
					}
				}
			}
		}
		float[] result = new float[out.size()];
		for (int i = 0; i < result.length; i++) {
			result[i] = out.get(i);
		}
		return result;
	}

	private static void addPart(List<Float> out, BlockPos at, BlockState anchor) {
		MovingPart part = anchor.getValue(MovingPartBlock.PART);
		int turns = MovingParts.turns(anchor.getValue(MovingPartBlock.FACING));
		addMesh(out, at, PartMesh.of(part), turns, Vec3.ZERO);
		part.limbs().forEach(limb -> addMesh(out, at, PartMesh.of(limb.part()), turns,
			new Vec3(limb.x(), limb.y(), limb.z())));
	}

	private static void addMesh(List<Float> out, BlockPos at, float[] mesh, int turns, Vec3 joint) {
		for (int i = 0; i < mesh.length; i += FLOATS_PER_VERTEX) {
			float[] place = turned(mesh[i] + (float) joint.x, mesh[i + 2] + (float) joint.z, turns);
			float[] normal = turned(mesh[i + 5], mesh[i + 7], turns);
			out.add(at.getX() + MIDDLE + place[0]);
			out.add(at.getY() + MIDDLE + mesh[i + 1] + (float) joint.y);
			out.add(at.getZ() + MIDDLE + place[1]);
			out.add(mesh[i + 3]);
			out.add(mesh[i + 4]);
			out.add(normal[0]);
			out.add(mesh[i + 6]);
			out.add(normal[1]);
		}
	}

	private static float[] turned(float x, float z, int turns) {
		return switch (turns) {
			case 1 -> new float[] {-z, x};
			case 2 -> new float[] {-x, -z};
			case 3 -> new float[] {z, -x};
			default -> new float[] {x, z};
		};
	}

	private static void addQuads(List<Float> out, BlockPos at, List<BakedQuad> quads) {
		for (BakedQuad quad : quads) {
			var normal = quad.direction().getUnitVec3i();
			float ox = at.getX() + normal.getX() * FACE_OFFSET;
			float oy = at.getY() + normal.getY() * FACE_OFFSET;
			float oz = at.getZ() + normal.getZ() * FACE_OFFSET;
			for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
				Vector3fc position = quad.position(i);
				long uv = quad.packedUV(i);
				out.add(ox + position.x());
				out.add(oy + position.y());
				out.add(oz + position.z());
				out.add(UVPair.unpackU(uv));
				out.add(UVPair.unpackV(uv));
				out.add((float) normal.getX());
				out.add((float) normal.getY());
				out.add((float) normal.getZ());
			}
		}
	}
}
