package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import org.junit.jupiter.api.Test;

class PublicServicesRailTest {
	private static final Village ALPHA = new Village(1, "Alpha", new Pos(0, 64, 0), 1L);

	@Test
	void activeLineToAnotherVillageConnectsIt() {
		CivWorldState state = linked(1, 2, EdgeStatus.ACTIVE);
		assertTrue(PublicServices.connectedByRail(state, ALPHA));
	}

	@Test
	void lineStillPlannedDoesNotConnect() {
		CivWorldState state = linked(1, 2, EdgeStatus.PLANNING);
		assertFalse(PublicServices.connectedByRail(state, ALPHA));
	}

	@Test
	void lineInsideOneVillageDoesNotConnect() {
		CivWorldState state = linked(1, 1, EdgeStatus.ACTIVE);
		assertFalse(PublicServices.connectedByRail(state, ALPHA));
	}

	private static CivWorldState linked(int fromVillage, int toVillage, EdgeStatus status) {
		CivWorldState state = new CivWorldState();
		state.rail.nodes.add(new RailNode(1, new Vec3d(0.5, 64, 0.5), CardinalDir.EAST, fromVillage, 1));
		state.rail.nodes.add(new RailNode(2, new Vec3d(300.5, 64, 0.5), CardinalDir.WEST, toVillage, 1));
		RailEdge edge = new RailEdge(3, EdgeKind.MAIN, 1, 2, List.of());
		edge.status = status;
		state.rail.edges.add(edge);
		return state;
	}
}
