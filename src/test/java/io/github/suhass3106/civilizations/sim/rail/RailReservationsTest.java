package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailReservationsTest {
	private static RailNetwork network() {
		RailNetwork n = new RailNetwork();
		RailNode node = new RailNode(n.newId(), new Vec3d(100.5, 65, 10.5), CardinalDir.EAST, 3, 7);
		n.nodes.add(node);
		n.reservedByNode.put(node.id(), Set.of(new Pos(90, 0, 10), new Pos(91, 0, 10)));
		return n;
	}

	@Test
	void footprintInAReserveIsBlocked() {
		assertTrue(RailReservations.blocked(network(), Set.of(new Pos(91, 64, 10), new Pos(92, 64, 10)), 3, -1));
		assertTrue(RailReservations.blocked(network(), Set.of(new Pos(90, 64, 10)), 4, 7));
	}

	@Test
	void ownStationIsNotBlockedByItsReserve() {
		assertFalse(RailReservations.blocked(network(), Set.of(new Pos(90, 64, 10)), 3, 7));
	}

	@Test
	void footprintBesideTheReserveIsFree() {
		assertFalse(RailReservations.blocked(network(), Set.of(new Pos(89, 64, 10), new Pos(90, 64, 11)), 3, -1));
	}
}
