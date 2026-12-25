package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.LoadedCatalog;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DepositTypeTest {
	private static final LoadedCatalog CATALOG = TestCatalogs.real();

	private static Set<Kind> visibleIn(String era) {
		return DepositType.visible(TestCatalogs.deposits(), era, CATALOG::era);
	}

	@Test
	void depositIsHiddenBeforeItsEra() {
		List<EraType> eras = TestCatalogs.eras().stream().sorted(Comparator.comparingInt(EraType::order)).toList();
		for (DepositType type : TestCatalogs.deposits()) {
			for (EraType era : eras) {
				boolean reached = era.order() >= CATALOG.era(type.era()).order();
				assertEquals(reached, visibleIn(era.id()).contains(type.kind()), type + " in " + era.id());
			}
		}
	}

	@Test
	void theFirstEraShowsNothingAndTheLastShowsAll() {
		Comparator<EraType> byOrder = Comparator.comparingInt(EraType::order);
		assertEquals(Set.of(), visibleIn(TestCatalogs.eras().stream().min(byOrder).orElseThrow().id()));
		assertEquals(Set.of(Kind.values()), visibleIn(TestCatalogs.eras().stream().max(byOrder).orElseThrow().id()));
	}

	@Test
	void depositOfAnUnknownEraStaysHidden() {
		List<DepositType> wrong = List.of(new DepositType(Kind.COAL, "no_such_era"));
		for (EraType era : TestCatalogs.eras()) {
			assertEquals(Set.of(), DepositType.visible(wrong, era.id(), CATALOG::era));
		}
	}

	@Test
	void eachKindHasAnEraThatExists() {
		List<String> eras = TestCatalogs.eras().stream().map(EraType::id).toList();
		assertTrue(TestCatalogs.deposits().stream().allMatch(type -> eras.contains(type.era())));
		assertFalse(TestCatalogs.deposits().isEmpty());
	}
}
