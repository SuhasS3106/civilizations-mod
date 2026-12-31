package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class VillagesTest {
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Village add(CivWorldState s, int id, Pos centre, int buildRadius) {
		Village v = new Village(id, "V" + id, centre, id);
		v.buildRadius = buildRadius;
		s.villages.add(v);
		return v;
	}

	@Test
	void nearestPicksClosest() {
		CivWorldState s = new CivWorldState();
		add(s, 1, new Pos(0, 64, 0), 0);
		add(s, 2, new Pos(50, 64, 0), 0);
		assertEquals(2, Villages.nearest(s, new Pos(40, 70, 0)).orElseThrow().id);
		assertTrue(Villages.nearest(new CivWorldState(), new Pos(0, 0, 0)).isEmpty());
	}

	@Test
	void containingPrefersLowerIdOnTie() {
		CivWorldState s = new CivWorldState();
		add(s, 2, new Pos(10, 64, 0), 20);
		add(s, 1, new Pos(-10, 64, 0), 20);
		assertEquals(1, Villages.containing(s, new Pos(0, 64, 0)).orElseThrow().id);
	}

	@Test
	void severalVillagesPickNearest() {
		CivWorldState s = new CivWorldState();
		add(s, 1, new Pos(0, 64, 0), 40);
		add(s, 2, new Pos(30, 64, 0), 40);
		add(s, 3, new Pos(60, 64, 0), 40);
		assertEquals(2, Villages.containing(s, new Pos(35, 64, 0)).orElseThrow().id);
		assertEquals(3, Villages.containing(s, new Pos(58, 64, 0)).orElseThrow().id);
	}

	@Test
	void containingUsesTheBuildRadius() {
		CivWorldState s = new CivWorldState();
		add(s, 1, new Pos(0, 64, 0), 30);
		assertEquals(1, Villages.containing(s, new Pos(25, 64, 0)).orElseThrow().id);
		assertEquals(Optional.empty(), Villages.containing(s, new Pos(35, 64, 0)));
	}

	@Test
	void allRuledByListsEveryVillageOfTheKingdom() {
		CivWorldState s = new CivWorldState();
		Village first = add(s, 1, new Pos(0, 64, 0), 0);
		Village second = add(s, 2, new Pos(50, 64, 0), 0);
		Kingdom k = Kingdoms.create(s, "Arden", 1);
		Kingdoms.addVillage(s, k, first);
		Kingdoms.addVillage(s, k, second);
		assertTrue(Villages.ruledBy(s, player).isEmpty());
		k.rulers.add(player);
		assertEquals(List.of(1, 2), Villages.allRuledBy(s, player).map(v -> v.id).toList());
		assertEquals(2, Villages.ruledBy(s, player, new Pos(40, 64, 0)).orElseThrow().id);
		assertEquals(1, Villages.ruledBy(s, player, new Pos(10, 64, 0)).orElseThrow().id);
		assertEquals(1, Villages.byId(s, 1).orElseThrow().id);
		assertTrue(Villages.byId(s, 9).isEmpty());
	}

	@Test
	void aBuildingIsFoundAtEachColumnOfItsFootprint() {
		CivWorldState s = new CivWorldState();
		Village town = add(s, 1, new Pos(0, 64, 0), 0);
		Set<Pos> strip = IntStream.range(0, 144).mapToObj(x -> new Pos(1000 - x, 64, 7)).collect(Collectors.toSet());
		town.buildings.add(new Building(1, "civilizations:jet_airfield", 1, new Pos(1000, 64, 7), 2, strip, 0, 0));
		assertTrue(Villages.hasBuildingAt(s, 1000, 7));
		assertTrue(Villages.hasBuildingAt(s, 857, 7));
		assertFalse(Villages.hasBuildingAt(s, 856, 7));
		assertFalse(Villages.hasBuildingAt(s, 1000, 8));
	}

	@Test
	void theDistanceToAVillageIgnoresTheHeight() {
		Village town = new Village(1, "Town", new Pos(10, 64, 0), 1L);
		assertEquals(5, town.distanceTo(new Vec3d(13, 0, -4)));
	}

	@Test
	void aChangedVillageIsStillFoundInASet() {
		Village town = new Village(1, "Town", new Pos(0, 64, 0), 1L);
		Set<Village> towns = new HashSet<>(List.of(town));
		town.citizens.add(new Citizen(town.newId(), "New", false, false));
		assertTrue(towns.contains(town));
	}
}
