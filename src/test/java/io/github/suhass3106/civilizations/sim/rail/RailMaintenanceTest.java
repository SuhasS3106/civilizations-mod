package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

final class RailMaintenanceTest {
	@Test
	void repairBrokenBedsOnlyRepairsLoadedEdges() {
		CivWorldState state = new CivWorldState();
		RailEdge loaded = new RailEdge(1, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(10, 64, 10), new Vec3d(50, 64, 10))));
		loaded.status = EdgeStatus.BLOCKED;
		loaded.blockedAt = new Pos(20, 64, 10);

		RailEdge unloaded = new RailEdge(2, EdgeKind.MAIN, 2, 3,
			List.of(CubicBezier3D.line(new Vec3d(2000, 64, 10), new Vec3d(2050, 64, 10))));
		unloaded.status = EdgeStatus.BLOCKED;
		unloaded.blockedAt = new Pos(2020, 64, 10);

		state.rail.edges.add(loaded);
		state.rail.edges.add(unloaded);

		int repaired = RailMaintenance.repairBrokenBeds(state, pos -> pos.x() < 100);

		assertEquals(1, repaired);
		assertEquals(EdgeStatus.ACTIVE, loaded.status);
		assertNull(loaded.blockedAt);
		assertEquals(EdgeStatus.BLOCKED, unloaded.status);
	}
}
