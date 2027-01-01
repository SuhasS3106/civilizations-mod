package io.github.suhass3106.civilizations.client.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.network.EdgeView;
import io.github.suhass3106.civilizations.network.RailSyncPayload;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import java.util.List;
import org.junit.jupiter.api.Test;

class ClientRailTest {
	private static EdgeView view(int id) {
		return new EdgeView(id, EdgeKind.MAIN, EdgeStatus.BUILDING, List.of(), 0, 1, 0, 1, List.of(0),
			Joints.NONE, List.of(), false);
	}

	@Test
	void fullReplacesAndDeltaRemoves() {
		ClientRail rail = new ClientRail();
		rail.apply(new RailSyncPayload(true, List.of(view(1), view(2)), List.of()));
		rail.apply(new RailSyncPayload(true, List.of(view(3)), List.of()));
		assertEquals(1, rail.edges().size());
		rail.apply(new RailSyncPayload(false, List.of(view(4)), List.of(3)));
		assertEquals(4, rail.edges().getFirst().id);
		assertEquals(3, rail.version());
	}

	@Test
	void disconnectClearsTheStore() {
		ClientRail rail = new ClientRail();
		rail.apply(new RailSyncPayload(true, List.of(view(1)), List.of()));
		rail.clear();
		assertTrue(rail.edges().isEmpty());
	}
}
