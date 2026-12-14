package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VillagesTest {
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Village add(CivWorldState s, int id, Pos centre) {
		Village v = new Village(id, "V" + id, centre, id);
		s.villages.add(v);
		return v;
	}

	@Test
	void discoverIsIdempotent() {
		CivWorldState s = new CivWorldState();
		Village first = Villages.discover(s, new Pos(10, 64, 10), 5L, 32);
		Village again = Villages.discover(s, new Pos(10, 64, 10), 6L, 32);
		assertSame(first, again);
		assertEquals(1, s.villages.size());
		Village second = Villages.discover(s, new Pos(100, 64, 100), 7L, 32);
		assertEquals(2, second.id);
		assertEquals("Village 2", second.name);
	}

	@Test
	void movedBellReusesUnclaimedVillage() {
		CivWorldState s = new CivWorldState();
		Village old = add(s, 1, new Pos(0, 64, 0));
		old.reputation.put(player, 12);
		Village found = Villages.discover(s, new Pos(20, 64, 0), 9L, 32);
		assertSame(old, found);
		assertEquals(new Pos(20, 64, 0), found.centre);
		assertEquals(12, found.reputation.get(player));
		assertEquals(1, s.villages.size());
	}

	@Test
	void ruledVillageIsNotMoved() {
		CivWorldState s = new CivWorldState();
		Village ruled = add(s, 1, new Pos(0, 64, 0));
		ruled.status = Village.Status.RULED;
		Village found = Villages.discover(s, new Pos(20, 64, 0), 9L, 32);
		assertEquals(new Pos(0, 64, 0), ruled.centre);
		assertEquals(2, found.id);
		assertEquals(2, s.villages.size());
	}

	@Test
	void farBellMakesNewVillage() {
		CivWorldState s = new CivWorldState();
		Village old = add(s, 1, new Pos(0, 64, 0));
		Village found = Villages.discover(s, new Pos(100, 64, 0), 9L, 32);
		assertEquals(2, found.id);
		assertEquals(new Pos(0, 64, 0), old.centre);
	}

	@Test
	void nearestPicksClosest() {
		CivWorldState s = new CivWorldState();
		add(s, 1, new Pos(0, 64, 0));
		add(s, 2, new Pos(50, 64, 0));
		assertEquals(2, Villages.nearest(s, new Pos(40, 70, 0)).orElseThrow().id);
		assertTrue(Villages.nearest(new CivWorldState(), new Pos(0, 0, 0)).isEmpty());
	}

	@Test
	void containingPrefersLowerIdOnTie() {
		CivWorldState s = new CivWorldState();
		add(s, 2, new Pos(10, 64, 0));
		add(s, 1, new Pos(-10, 64, 0));
		assertEquals(1, Villages.containing(s, new Pos(0, 64, 0), 20).orElseThrow().id);
	}

	@Test
	void severalVillagesPickNearest() {
		CivWorldState s = new CivWorldState();
		add(s, 1, new Pos(0, 64, 0));
		add(s, 2, new Pos(30, 64, 0));
		add(s, 3, new Pos(60, 64, 0));
		assertEquals(2, Villages.containing(s, new Pos(35, 64, 0), 40).orElseThrow().id);
		assertEquals(3, Villages.containing(s, new Pos(58, 64, 0), 40).orElseThrow().id);
	}

	@Test
	void containingUsesBuildRadiusWhenRuled() {
		CivWorldState s = new CivWorldState();
		Village ruled = add(s, 1, new Pos(0, 64, 0));
		ruled.status = Village.Status.RULED;
		ruled.buildRadius = 30;
		add(s, 2, new Pos(200, 64, 0));
		assertEquals(1, Villages.containing(s, new Pos(25, 64, 0), 10).orElseThrow().id);
		assertEquals(Optional.empty(), Villages.containing(s, new Pos(35, 64, 0), 10));
		assertEquals(2, Villages.containing(s, new Pos(205, 64, 0), 10).orElseThrow().id);
		assertEquals(Optional.empty(), Villages.containing(s, new Pos(215, 64, 0), 10));
	}

	@Test
	void ruledByFindsTheRulersVillage() {
		CivWorldState s = new CivWorldState();
		Village v = add(s, 1, new Pos(0, 64, 0));
		add(s, 2, new Pos(50, 64, 0));
		assertTrue(Villages.ruledBy(s, player).isEmpty());
		v.status = Village.Status.RULED;
		Kingdom k = new Kingdom(1);
		k.rulers.add(player);
		k.villageIds.add(1);
		s.kingdoms.add(k);
		assertEquals(1, Villages.ruledBy(s, player).orElseThrow().id);
		assertEquals(1, Villages.byId(s, 1).orElseThrow().id);
		assertTrue(Villages.byId(s, 9).isEmpty());
	}

	@Test
	void allRuledByListsEveryVillageOfTheKingdom() {
		CivWorldState s = new CivWorldState();
		add(s, 1, new Pos(0, 64, 0)).status = Village.Status.RULED;
		add(s, 2, new Pos(50, 64, 0)).status = Village.Status.RULED;
		Kingdom k = new Kingdom(1);
		k.rulers.add(player);
		k.villageIds.add(1);
		k.villageIds.add(2);
		s.kingdoms.add(k);
		assertEquals(java.util.List.of(1, 2), Villages.allRuledBy(s, player).map(v -> v.id).toList());
		assertEquals(2, Villages.ruledBy(s, player, new Pos(40, 64, 0)).orElseThrow().id);
		assertEquals(1, Villages.ruledBy(s, player, new Pos(10, 64, 0)).orElseThrow().id);
	}
}
