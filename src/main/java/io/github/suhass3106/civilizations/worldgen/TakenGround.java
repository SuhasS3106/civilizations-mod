package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.TemplateShapes;
import java.util.BitSet;

final class TakenGround {
	static final int EDGE = 3;

	private static final int STREET_MARGIN = 3;
	private static final int WALL_MARGIN = 3;
	private static final int PLANT_MARGIN = 2;

	private final BitSet taken = new BitSet();
	private final int minX;
	private final int minZ;
	private final int size;

	TakenGround(SettlementPlan plan, TemplateShapes shapes) {
		GroundPad pad = plan.site().pad();
		minX = pad.centreX() - pad.halfX() - EDGE;
		minZ = pad.centreZ() - pad.halfZ() - EDGE;
		size = 2 * (pad.halfX() + EDGE) + 1;
		PlanBlocks.streets(plan).forEach(street -> take(street.minX() - STREET_MARGIN, street.minZ() - STREET_MARGIN,
			street.maxX() + STREET_MARGIN, street.maxZ() + STREET_MARGIN));
		plan.plots().forEach(plot ->
			takeTemplate(shapes, plot.templateId(), plot.rotation(), plot.origin(), shapes.buffer(plot.definitionId())));
		plan.wall().forEach(wall -> takeTemplate(shapes, wall.templateId(), wall.rotation(), wall.origin(), WALL_MARGIN));
		plan.plants().forEach(plant -> takeAround(plant.pos(), PLANT_MARGIN));
		plan.lamps().forEach(lamp -> takeAround(lamp, PLANT_MARGIN));
	}

	boolean near(int x, int z, int distance) {
		int fromZ = Math.max(z - distance, minZ) - minZ;
		int toZ = Math.min(z + distance, minZ + size - 1) - minZ;
		for (int row = Math.max(x - distance, minX) - minX; row <= Math.min(x + distance, minX + size - 1) - minX; row++) {
			int found = taken.nextSetBit(row * size + fromZ);
			if (found >= 0 && found <= row * size + toZ) {
				return true;
			}
		}
		return false;
	}

	private void takeTemplate(TemplateShapes shapes, String id, int rotation, Pos origin, int margin) {
		shapes.get(id, rotation).footprint()
			.forEach(column -> takeAround(origin.offset(column.x(), 0, column.z()), margin));
	}

	private void takeAround(Pos pos, int margin) {
		take(pos.x() - margin, pos.z() - margin, pos.x() + margin, pos.z() + margin);
	}

	private void take(int fromX, int fromZ, int toX, int toZ) {
		int firstZ = Math.max(fromZ, minZ) - minZ;
		int lastZ = Math.min(toZ, minZ + size - 1) - minZ;
		for (int x = Math.max(fromX, minX); x <= Math.min(toX, minX + size - 1) && firstZ <= lastZ; x++) {
			taken.set((x - minX) * size + firstZ, (x - minX) * size + lastZ + 1);
		}
	}
}
