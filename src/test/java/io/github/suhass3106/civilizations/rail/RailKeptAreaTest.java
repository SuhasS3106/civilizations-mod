package io.github.suhass3106.civilizations.rail;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class RailKeptAreaTest {
	private static final Vec3d NODE = new Vec3d(168.0, 103, -1012.5);

	private static CivWorldState stationWithThroat() {
		CivWorldState state = new CivWorldState();
		state.rail.edges.add(new RailEdge(7, EdgeKind.THROAT, 5, 5,
			List.of(CubicBezier3D.line(NODE, new Vec3d(168.0, 103, -972.5)))));
		return state;
	}

	private static RailEdge mainFromTheNode() {
		return new RailEdge(11, EdgeKind.MAIN, 5, 2,
			List.of(CubicBezier3D.line(NODE, new Vec3d(168.0, 103, -1200.5))));
	}

	@Test
	void mainLineKeepsTheThroatWallAtItsNode() {
		Predicate<Pos> kept = RailConstructionService.keptArea(stationWithThroat(), mainFromTheNode());
		assertTrue(kept.test(new Pos(165, 102, -1012)));
		assertTrue(kept.test(new Pos(171, 104, -1013)));
	}

	@Test
	void mainLineDoesNotKeepGroundAwayFromTheThroat() {
		Predicate<Pos> kept = RailConstructionService.keptArea(stationWithThroat(), mainFromTheNode());
		assertFalse(kept.test(new Pos(168, 103, -1030)));
		assertFalse(kept.test(new Pos(165, 102, -1020)));
	}

	@Test
	void mainLineWithoutAThroatKeepsNothing() {
		Predicate<Pos> kept = RailConstructionService.keptArea(new CivWorldState(), mainFromTheNode());
		assertFalse(kept.test(new Pos(165, 102, -1012)));
	}
}
