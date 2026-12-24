package io.github.suhass3106.civilizations.military.bench;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BenchPlacesTest {
	@ParameterizedTest
	@ValueSource(ints = {80, 120, 160, 200, 240, 300})
	void noTwoSoldiersGetOnePlace(int size) {
		List<BenchPlace> places = BenchPlace.battle(size);
		assertEquals(size, places.size());
		for (int i = 0; i < size; i++) {
			for (int j = i + 1; j < size; j++) {
				BenchPlace a = places.get(i);
				BenchPlace b = places.get(j);
				assertTrue(Math.hypot(a.x() - b.x(), a.z() - b.z()) > 0.59, a + " and " + b);
			}
		}
	}

	@Test
	void battleOf240Has140InCloseCombatAnd100Archers() {
		List<BenchPlace> places = BenchPlace.battle(240);
		assertEquals(100, places.stream().filter(BenchPlace::archer).count());
		assertEquals(120, places.stream().filter(BenchPlace::armoured).count());
		assertEquals(60, places.stream().filter(BenchPlace::shield).count());
	}

	@Test
	void theControlBattleHasNoSoldiers() {
		assertEquals(List.of(), BenchPlace.battle(0));
	}

	@Test
	void noArcherStandsDirectlyBehindAnArcher() {
		List<BenchPlace> archers = BenchPlace.battle(300).stream().filter(BenchPlace::archer).toList();
		for (BenchPlace archer : archers) {
			assertEquals(1, archers.stream().filter(other -> Math.signum(other.x()) == Math.signum(archer.x())
				&& Math.abs(other.z() - archer.z()) < 0.8).count());
			assertTrue(Math.abs(archer.z()) < 28, "the archer is on the field");
		}
	}

	@Test
	void targetsAreEnemiesWhoTargetEachOther() {
		List<BenchPlace> places = BenchPlace.battle(240);
		for (int i = 0; i < places.size(); i++) {
			BenchPlace target = places.get(places.get(i).target());
			assertEquals(i, target.target());
			assertEquals(-Math.signum(places.get(i).x()), Math.signum(target.x()));
			assertEquals(places.get(i).archer(), target.archer());
		}
	}
}
