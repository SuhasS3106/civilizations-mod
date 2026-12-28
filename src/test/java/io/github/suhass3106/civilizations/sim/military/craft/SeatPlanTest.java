package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Change;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Human;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Kind;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan.Npc;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SeatPlanTest {
	private static final List<String> TANK_SEATS = List.of("driver", "gunner", "loader");
	private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");
	private static final SoldierId SOLDIER_1 = new SoldierId(1, 1);
	private static final SoldierId SOLDIER_2 = new SoldierId(1, 2);
	private static final SoldierId SOLDIER_3 = new SoldierId(1, 3);

	@Test
	void anEmptySeatIsTakenImmediately() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of("driver", new Human(ALICE)));
		Change change = plan.move(ALICE, "gunner");
		assertEquals(Kind.MOVED, change.kind());
		assertEquals(Optional.of("gunner"), change.plan().seatOf(ALICE));
		assertEquals(new SeatPlan.Nobody(), change.plan().occupant("driver"));
		assertTrue(change.getsOut().isEmpty());
	}

	@Test
	void aSoldierChangesPlaces() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of(
			"driver", new Human(ALICE),
			"gunner", new Npc(SOLDIER_1)
		));
		Change change = plan.move(ALICE, "gunner");
		assertEquals(Kind.SWAPPED, change.kind());
		assertEquals(Optional.of("gunner"), change.plan().seatOf(ALICE));
		assertEquals(new Npc(SOLDIER_1), change.plan().occupant("driver"));
		assertTrue(change.getsOut().isEmpty());
	}

	@Test
	void aPlayerIsAsked() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of(
			"driver", new Human(ALICE),
			"gunner", new Human(BOB)
		));
		Change change = plan.move(ALICE, "gunner");
		assertEquals(Kind.ASKS, change.kind());
		assertEquals(plan, change.plan());
		assertTrue(change.getsOut().isEmpty());
	}

	@Test
	void aFullVehiclePutsTheDriverOut() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of(
			"driver", new Npc(SOLDIER_1),
			"gunner", new Npc(SOLDIER_2),
			"loader", new Npc(SOLDIER_3)
		));
		Change change = plan.enter(ALICE);
		assertEquals(Kind.SWAPPED, change.kind());
		assertEquals(Optional.of("driver"), change.plan().seatOf(ALICE));
		assertEquals(Optional.of(SOLDIER_1), change.getsOut());
	}

	@Test
	void aPlayerWhoGivesTheSeatToAPlayerOnTheDeckKeepsASeat() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of(
			"driver", new Human(BOB),
			"gunner", new Npc(SOLDIER_1),
			"loader", new Npc(SOLDIER_2)
		));
		SeatPlan swapped = plan.swap(ALICE, "driver");
		assertEquals(Optional.of("driver"), swapped.seatOf(ALICE));
		assertEquals(Optional.of("gunner"), swapped.seatOf(BOB));
	}

	@Test
	void aFullVehicleOfPlayersDoesNotSwapWithTheDeck() {
		SeatPlan plan = new SeatPlan(List.of("driver"), Map.of("driver", new Human(BOB)));
		assertEquals(plan, plan.swap(ALICE, "driver"));
	}

	@Test
	void nextGoesAroundAndSkipsPlayers() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of(
			"driver", new Human(ALICE),
			"gunner", new Human(BOB),
			"loader", new Npc(SOLDIER_1)
		));
		assertEquals(Optional.of("loader"), plan.next(ALICE));
		SeatPlan moved = plan.move(ALICE, "loader").plan();
		assertEquals(Optional.of("driver"), moved.next(ALICE));
	}

	@Test
	void anUnknownSeatIsRefused() {
		SeatPlan plan = new SeatPlan(TANK_SEATS, Map.of("driver", new Human(ALICE)));
		Change change = plan.move(ALICE, "turret");
		assertEquals(Kind.REFUSED, change.kind());
		assertEquals(plan, change.plan());
	}
}
