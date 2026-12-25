package io.github.suhass3106.civilizations.sim.military.portal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PortalGuardsTest {
	private static final int SEARCH = 182;
	private static final Optional<PlayerRef> RULER = Optional.of(new PlayerRef(new UUID(1, 1)));
	private static final Optional<PlayerRef> ENEMY = Optional.of(new PlayerRef(new UUID(2, 2)));
	private static final Pos GUARD = new Pos(0, 64, 0);

	private final CivWorldState state = new CivWorldState();
	private final Village town = guarded(1, GUARD);

	private Village guarded(int id, Pos place) {
		Village village = new Village(id, "Arden " + id, place, 0);
		village.buildings.add(new Building(1, Building.PORTAL_GUARD, 1, place, 0, Set.of(place), 0, 0));
		state.villages.add(village);
		Kingdom kingdom = Kingdoms.create(state, village.name, 0);
		Kingdoms.addVillage(state, kingdom, village);
		RULER.ifPresent(kingdom.rulers::add);
		return village;
	}

	@Test
	void onlyTheRulerPassesTheGuard() {
		assertTrue(PortalGuards.guarding(state, GUARD, RULER).isEmpty());
		assertEquals(Optional.of(town), PortalGuards.guarding(state, GUARD, ENEMY));
		assertEquals(Optional.of(town), PortalGuards.guarding(state, GUARD, Optional.empty()));
	}

	@Test
	void theRadiusIs128Blocks() {
		assertTrue(PortalGuards.guarding(state, GUARD.offset(128, 100, 0), ENEMY).isPresent());
		assertTrue(PortalGuards.guarding(state, GUARD.offset(129, 0, 0), ENEMY).isEmpty());
	}

	@Test
	void destroyedGuardProtectsNothing() {
		town.buildings.clear();
		assertTrue(PortalGuards.guarding(state, GUARD, ENEMY).isEmpty());
	}

	@Test
	void theExitIsSoFarThatNoGuardedPortalIsNearIt() {
		Pos exit = PortalGuards.exit(state, GUARD, ENEMY, SEARCH, place -> true).orElseThrow();
		assertTrue(exit.horizontalDistance(GUARD) > PortalGuards.RADIUS + SEARCH);
		assertEquals(GUARD.y(), exit.y());
	}

	@Test
	void twoGuardsMoveTheExitOutsideBoth() {
		Pos second = GUARD.offset(300, 0, 0);
		guarded(2, second);
		Pos exit = PortalGuards.exit(state, GUARD, ENEMY, SEARCH, place -> true).orElseThrow();
		assertTrue(exit.horizontalDistance(GUARD) > PortalGuards.RADIUS + SEARCH);
		assertTrue(exit.horizontalDistance(second) > PortalGuards.RADIUS + SEARCH);
	}

	@Test
	void thereIsNoExitWhenTheWorldBorderIsTooSmall() {
		assertTrue(PortalGuards.exit(state, GUARD, ENEMY, SEARCH, place -> place.horizontalDistance(GUARD) < 100).isEmpty());
	}
}
