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
		Village first = Villages.discover(s, new Pos(10, 64, 10), 5L);
		Village again = Villages.discover(s, new Pos(10, 64, 10), 6L);
		assertSame(first, again);
		assertEquals(1, s.villages.size());
		Village second = Villages.discover(s, new Pos(100, 64, 100), 7L);
		assertEquals(2, second.id);
		assertEquals("Village 2", second.name);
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
}
