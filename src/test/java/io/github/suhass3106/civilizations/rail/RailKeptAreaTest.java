package io.github.suhass3106.civilizations.rail;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import java.util.List;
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

	private static boolean isKept(CivWorldState state, RailEdge edge, Pos pos) {
		return RailConstructionService.keptArea(state, edge, ChunkKey.ofBlock(pos.x(), pos.z())).test(pos);
	}

	@Test
	void mainLineKeepsTheThroatWallAtItsNode() {
		assertTrue(isKept(stationWithThroat(), mainFromTheNode(), new Pos(165, 102, -1012)));
		assertTrue(isKept(stationWithThroat(), mainFromTheNode(), new Pos(171, 104, -1013)));
	}

	@Test
	void mainLineDoesNotKeepGroundAwayFromTheThroat() {
		assertFalse(isKept(stationWithThroat(), mainFromTheNode(), new Pos(168, 103, -1030)));
		assertFalse(isKept(stationWithThroat(), mainFromTheNode(), new Pos(165, 102, -1020)));
	}

	@Test
	void mainLineWithoutAThroatKeepsNothing() {
		assertFalse(isKept(new CivWorldState(), mainFromTheNode(), new Pos(165, 102, -1012)));
	}

	@Test
	void aLineKeepsTheTrackOfAnOlderLineThatItCrosses() {
		CivWorldState state = new CivWorldState();
		RailEdge old = new RailEdge(8, EdgeKind.MAIN, 3, 4,
			List.of(CubicBezier3D.line(new Vec3d(68, 103, -1100.5), new Vec3d(268, 103, -1100.5))));
		old.status = EdgeStatus.ACTIVE;
		ChunkIndex.reindex(old);
		state.rail.edges.add(old);
		assertTrue(isKept(state, mainFromTheNode(), new Pos(168, 103, -1101)));
		assertFalse(isKept(state, mainFromTheNode(), new Pos(168, 103, -1110)));
		assertFalse(isKept(state, mainFromTheNode(), new Pos(168, 92, -1101)));
	}
}
