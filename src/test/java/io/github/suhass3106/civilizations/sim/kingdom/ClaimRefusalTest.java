package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ClaimRefusalTest {
	private final ClaimScene scene = new ClaimScene();

	private void assertRefused(ClaimRefusal expected) {
		CivWorldState before = scene.state.copy();
		assertEquals(Optional.of(expected), scene.refusal());
		Claims.ClaimResult result = Claims.start(scene.state, scene.district, Optional.ofNullable(scene.holder),
			scene.parent, ClaimScene.SITE, 1L);
		assertEquals(expected, assertInstanceOf(Claims.Refused.class, result).reason());
		assertEquals(before, scene.state);
	}

	@Test
	void freeLandIsNotRefused() {
		assertEquals(Optional.empty(), scene.refusal());
	}

	@Test
	void aParentWithoutAKingdomIsRefused() {
		scene.own.villageIds.clear();
		assertRefused(ClaimRefusal.NO_KINGDOM);
	}

	@Test
	void landOfASettlementIsRefused() {
		scene.district = new Territory.District("0:0:1", null);
		assertRefused(ClaimRefusal.NOT_RESOURCE_LAND);
	}

	@Test
	void claimedLandIsRefused() {
		scene.state.claimedLands.put(ClaimScene.LAND, scene.rival.id);
		assertRefused(ClaimRefusal.LAND_CLAIMED);
	}

	@Test
	void landOfAnActiveKingdomIsRefused() {
		scene.holder = new Territory.Holder("0:0", scene.rival.id, "Birch", 2);
		assertRefused(ClaimRefusal.HELD_BY_OTHER);
	}

	@Test
	void landOfAKingdomThatIsNotActiveIsRefused() {
		scene.holder = new Territory.Holder("5:5", null, "Cedar", 3);
		assertRefused(ClaimRefusal.HELD_BY_OTHER);
	}

	@Test
	void landThatTheKingdomHeldFromTheStartIsNotRefused() {
		scene.holder = new Territory.Holder("0:0", scene.own.id, "Ash", 1);
		assertEquals(Optional.empty(), scene.refusal());
	}

	@Test
	void aSecondOutpostOnTheSameLandIsRefused() {
		scene.claim();
		scene.parent.treasury.deposit(Claims.OUTPOST_COINS);
		scene.parent.stockpile.add(Goods.WOOD, Claims.OUTPOST_WOOD);
		assertRefused(ClaimRefusal.OUTPOST_EXISTS);
	}

	@Test
	void landTooFarFromTheParentIsRefused() {
		assertEquals(Optional.empty(), scene.refusal(new Pos(Claims.MAX_DISTANCE, 70, 0)));
		assertEquals(Optional.of(ClaimRefusal.TOO_FAR), scene.refusal(new Pos(Claims.MAX_DISTANCE + 1, 70, 0)));
	}

	@Test
	void aParentWithTooFewCoinsIsRefused() {
		scene.parent.treasury.withdraw(1);
		assertRefused(ClaimRefusal.CANNOT_PAY);
	}

	@Test
	void aParentWithTooLittleWoodIsRefused() {
		scene.parent.stockpile.remove(Goods.WOOD, 1);
		assertRefused(ClaimRefusal.CANNOT_PAY);
	}

	@Test
	void aParentWithTooFewBuildersIsRefused() {
		scene.parent.citizens.removeLast();
		assertRefused(ClaimRefusal.NOT_ENOUGH_BUILDERS);
	}

	@Test
	void aNewClaimDoesNotGetTheIdOfACancelledOne() {
		Village first = scene.claim();
		scene.state.claimedLands.put(ClaimScene.LAND, scene.rival.id);
		Claims.finish(scene.state, first);
		assertFalse(scene.state.villages.contains(first));
		scene.state.claimedLands.clear();
		Village second = scene.claim();
		assertEquals(first.id + 1, second.id);
	}
}
