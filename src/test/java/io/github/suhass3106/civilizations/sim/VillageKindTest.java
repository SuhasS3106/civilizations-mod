package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.kingdom.war.TownHallClock;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class VillageKindTest {
	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 10);
	private final Kingdom brenn = scene.kingdom("Brenn", 10);
	private final Village home = scene.capital(arden);
	private final Village complex = scene.village(arden, 4);

	VillageKindTest() {
		complex.kind = VillageKind.COMPLEX;
		complex.parentId = home.id;
	}

	@Test
	void aComplexSpreadsLandAndAnOutpostDoesNot() {
		assertTrue(complex.landKey().isPresent());
		complex.kind = VillageKind.OUTPOST;
		assertTrue(complex.landKey().isEmpty());
	}

	@Test
	void aComplexPaysNoTaxesAndTheParentPaysTheWages() {
		complex.taxRate = 1;
		complex.citizens.forEach(citizen -> citizen.job = Job.BUILDER);
		complex.jobTargets.put(Job.BUILDER, 4);
		home.treasury.deposit(100);
		DailyStep.run(complex, Claims.payer(state, complex).orElseThrow(), SimConfig.defaults(), new NameGenerator(1), 1);
		assertEquals(96, home.treasury.balance());
		assertEquals(0, complex.treasury.balance());
		assertEquals(home.approval.value(), complex.approval.value());
		assertNull(complex.need);
	}

	@Test
	void aComplexIsNoTownOfTheKingdom() {
		assertEquals(List.of(home), Occupation.towns(state, arden));
	}

	@Test
	void aFlagNeedsNoTownHallToHoldForADay() {
		assertEquals(TownHallClock.HOLD_TICKS, TownHallClock.needed(complex));
		assertEquals(0, TownHallClock.needed(home));
	}

	@Test
	void theWinnerOfAComplexPaysForItFromItsOwnTown() {
		Occupation.capture(state, TopicTree.EMPTY, brenn, complex, 0);
		assertEquals(Optional.of(brenn), Kingdoms.of(state, complex.id));
		assertEquals(Optional.of(scene.capital(brenn)), Claims.payer(state, complex));
		assertFalse(state.military.records.holdings.containsKey(complex.id));
		Claims.followParents(state);
		assertEquals(Optional.of(brenn), Kingdoms.of(state, complex.id));
	}

	@Test
	void aComplexStaysWithItsKingdomWhenTheParentTownIsLost() {
		Village second = scene.village(arden, 5);
		Occupation.capture(state, TopicTree.EMPTY, brenn, home, 0);
		assertEquals(Optional.of(arden), Kingdoms.of(state, complex.id));
		assertEquals(Optional.of(second), Claims.payer(state, complex));
	}

	@Test
	void theLastTownTakesTheComplexWithIt() {
		Occupation.capture(state, TopicTree.EMPTY, brenn, home, 0);
		assertEquals(Optional.of(brenn), Kingdoms.of(state, complex.id));
		assertEquals(Optional.of(scene.capital(brenn)), Claims.payer(state, complex));
	}
}
