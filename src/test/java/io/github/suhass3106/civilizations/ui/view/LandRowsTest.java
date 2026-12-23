package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class LandRowsTest {
	private static final String NEAR = "r:1:0:0";
	private static final String FAR = "r:2:0:0";
	private final CivWorldState state = new CivWorldState();
	private final Kingdom own = Kingdoms.create(state, "Ash", 1);
	private final Kingdom rival = Kingdoms.create(state, "Birch", 2);
	private final Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	private final List<ResourcesViews.KnownLand> lands = new ArrayList<>();

	LandRowsTest() {
		state.villages.add(parent);
		Kingdoms.addVillage(state, own, parent);
		parent.treasury.deposit(Claims.OUTPOST_COINS);
		parent.stockpile.add(Goods.WOOD, Claims.OUTPOST_WOOD);
		for (int i = 0; i < Claims.OUTPOST_BUILDERS; i++) {
			Citizen citizen = new Citizen(parent.newId(), "Ada " + i, false, false);
			citizen.job = Job.BUILDER;
			parent.citizens.add(citizen);
		}
	}

	private void know(String key, int x, Territory.Holder holder) {
		lands.add(new ResourcesViews.KnownLand(new Territory.District(key, Resource.WOOD),
			Optional.ofNullable(holder), x, 0));
	}

	private List<ViewPart.LandRow> rows(String here) {
		return ResourcesViews.lands(state, parent, lands, Optional.ofNullable(here));
	}

	@Test
	void theLandUnderTheRulerComesFirstAndThenTheNearest() {
		know("r:3:0:0", 900, null);
		know(FAR, 1200, null);
		know(NEAR, 300, null);
		assertEquals(List.of(FAR, NEAR, "r:3:0:0"), rows(FAR).stream().map(ViewPart.LandRow::key).toList());
	}

	@Test
	void aRowShowsThePlaceAndTheDistanceFromTheParent() {
		know(NEAR, 300, null);
		assertEquals(List.of(new ViewPart.LandRow(NEAR, Resource.WOOD, 300, 0, 300, true, Optional.empty())),
			rows(NEAR));
	}

	@Test
	void aRowShowsWhyAClaimIsRefused() {
		parent.treasury.withdraw(1);
		know(NEAR, 300, null);
		assertEquals(Optional.of(ClaimRefusal.CANNOT_PAY), rows(null).getFirst().refusal());
	}

	@Test
	void landOfAnotherKingdomShowsOnlyUnderTheRuler() {
		know(NEAR, 300, new Territory.Holder("0:0", rival.id, "Birch", 2));
		assertTrue(rows(null).isEmpty());
		assertEquals(Optional.of(ClaimRefusal.HELD_BY_OTHER), rows(NEAR).getFirst().refusal());
	}

	@Test
	void landWithAnOwnOutpostIsNotShown() {
		Village outpost = new Village(2, "Outpost 2", new Pos(300, 64, 0), 2L);
		outpost.kind = VillageKind.OUTPOST;
		outpost.districtKey = NEAR;
		state.villages.add(outpost);
		Kingdoms.addVillage(state, own, outpost);
		know(NEAR, 300, null);
		assertTrue(rows(NEAR).isEmpty());
	}

	@Test
	void theListIsShort() {
		for (int i = 0; i < 20; i++) {
			know("r:" + i + ":1:0", 100 * i, null);
		}
		assertEquals(ResourcesViews.MAX_LANDS, rows(null).size());
		assertFalse(rows(null).getFirst().here());
	}
}
