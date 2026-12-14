package io.github.suhass3106.civilizations.client.train;

import io.github.suhass3106.civilizations.sim.rail.train.CarInterior;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

public final class CoachModel {
	private static final float BED = 24;
	private static final float FLOOR = BED - 16 * (float) CarInterior.FLOOR;
	private static final float ROOF = BED - 48;
	private static final float SILL = FLOOR - 10;
	private static final float LINTEL = ROOF + 6;
	private static final float SIDE = 17;
	private static final float WALL = 2;
	private static final float HALF = (float) CarKind.COACH.length() * 8;
	private static final float POST = 8;
	private static final float WINDOW = 16;
	private static final float DOOR = 6;
	private static final int TEXTURE = 16;

	private CoachModel() {
	}

	public static LayerDefinition shell() {
		CubeListBuilder cubes = CubeListBuilder.create().texOffs(0, 0)
			.addBox(-SIDE, FLOOR, -HALF, 2 * SIDE, BED - FLOOR, 2 * HALF)
			.addBox(-SIDE, ROOF - WALL, -HALF, 2 * SIDE, WALL, 2 * HALF);
		for (float side : new float[] {-SIDE, SIDE - WALL}) {
			cubes.addBox(side, SILL, -HALF, WALL, FLOOR - SILL, 2 * HALF);
			cubes.addBox(side, ROOF, -HALF, WALL, LINTEL - ROOF, 2 * HALF);
			for (float z = -HALF; z < HALF; z += POST + WINDOW) {
				cubes.addBox(side, LINTEL, z, WALL, SILL - LINTEL, POST);
			}
		}
		for (float end : new float[] {-HALF, HALF - WALL}) {
			cubes.addBox(-SIDE, ROOF, end, SIDE - DOOR, FLOOR - ROOF, WALL);
			cubes.addBox(DOOR, ROOF, end, SIDE - DOOR, FLOOR - ROOF, WALL);
		}
		int perSide = 4;
		for (int row = 0; row < perSide; row++) {
			float z = (row - (perSide - 1) / 2F) * 16;
			for (float x : new float[] {-SIDE + WALL, SIDE - WALL - 8}) {
				cubes.addBox(x, FLOOR - 8, z - 5, 8, 8, 10);
			}
		}
		return layer(cubes);
	}

	public static LayerDefinition glass() {
		CubeListBuilder cubes = CubeListBuilder.create().texOffs(0, 0);
		for (float side : new float[] {-SIDE + WALL / 2 - 0.25F, SIDE - WALL / 2 - 0.25F}) {
			for (float z = -HALF + POST; z < HALF; z += POST + WINDOW) {
				cubes.addBox(side, LINTEL, z, 0.5F, SILL - LINTEL, WINDOW);
			}
		}
		return layer(cubes);
	}

	public static LayerDefinition lamps() {
		CubeListBuilder cubes = CubeListBuilder.create().texOffs(0, 0);
		for (float z : new float[] {-32, 0, 32}) {
			cubes.addBox(-2, ROOF, z - 2, 4, 1, 4);
		}
		return layer(cubes);
	}

	private static LayerDefinition layer(CubeListBuilder cubes) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("part", cubes, PartPose.ZERO);
		return LayerDefinition.create(mesh, TEXTURE, TEXTURE);
	}
}
