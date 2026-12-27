package io.github.suhass3106.civilizations.sim.growth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SiteSearchTest {
	private static final Pos CENTRE = new Pos(0, 65, 0);
	private static final int BUFFER = 2;
	private static final LevelDefinition LEVEL = new LevelDefinition("t/house", List.of(new CoinsCost(20)), List.of(),
		new Effects(2, 0, 0, 0, false, 0));

	private static Template house() {
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < 3; x++) {
			for (int z = 0; z < 3; z++) {
				footprint.add(new Pos(x, 0, z));
			}
		}
		return new Template("t/house", Map.of(), footprint, new Pos(1, 1, 0), Optional.empty());
	}

	private static List<Template> rotations() {
		Template t = house();
		return List.of(t, t, t, t);
	}

	private static Village village(int radius) {
		Village v = new Village(1, "Ashford", CENTRE, 1L);
		v.buildRadius = radius;
		v.treasury.deposit(1000);
		return v;
	}

	private static Set<Pos> road(int length) {
		Set<Pos> road = new HashSet<>();
		for (int x = 1; x <= length; x++) {
			road.add(new Pos(x, 64, 0));
		}
		return RoadNetwork.connected(CENTRE, road);
	}

	private static Set<Pos> columns(Set<Pos> positions) {
		Set<Pos> columns = new HashSet<>();
		positions.forEach(p -> columns.add(new Pos(p.x(), 0, p.z())));
		return columns;
	}

	@Test
	void skipsASiteInAStationThroatArea() {
		Set<Pos> network = road(10);
		SiteSearch.Site first = SiteSearch.find(village(48), LEVEL, BUFFER, rotations(), network, 2000).orElseThrow();
		RailNetwork rail = new RailNetwork();
		RailNode node = new RailNode(rail.newId(), Vec3d.ZERO, CardinalDir.EAST, 99, 1);
		rail.nodes.add(node);
		rail.reservedByNode.put(node.id(), columns(first.placed().footprint()));
		SiteSearch.Site next = SiteSearch.find(village(48), LEVEL, BUFFER, rotations(), network, 2000, List.of(), rail)
			.orElseThrow();
		assertTrue(columns(next.placed().footprint()).stream().noneMatch(columns(first.placed().footprint())::contains));
	}

	@Test
	void findsSiteNextToRoad() {
		Set<Pos> network = road(10);
		SiteSearch.Site site = SiteSearch.find(village(48), LEVEL, BUFFER, rotations(), network, 2000).orElseThrow();
		assertTrue(RoadNetwork.touches(site.placed().entrance(), network));
		Set<Pos> roadColumns = columns(network);
		assertTrue(columns(site.placed().footprint()).stream().noneMatch(roadColumns::contains));
	}

	private static Optional<SiteSearch.Site> findOn(SiteSearch.Ground ground, int tries) {
		return SiteSearch.findWithRoom(village(48), LEVEL, BUFFER, List.of(rotations()), road(12), tries, List.of(),
			new RailNetwork(), Set.of(), ground);
	}

	@Test
	void goesAlongTheRoadToTheGroundThatFitsWithoutLossOfTries() {
		SiteSearch.Site site = findOn((found, template) -> Optional.of(found).filter(at -> at.origin().x() >= 9), 1)
			.orElseThrow();
		assertEquals(9, site.origin().x());
		assertTrue(findOn((found, template) -> Optional.empty(), 2000).isEmpty());
	}

	@Test
	void takesTheHeightOfTheGround() {
		SiteSearch.Site site = findOn((found, template) -> {
			Pos lower = new Pos(found.origin().x(), 63, found.origin().z());
			return Optional.of(new SiteSearch.Site(lower, found.rotation(), template.at(lower)));
		}, 2000).orElseThrow();
		assertEquals(64, site.placed().entrance().y());
	}

	@Test
	void nearestRoadFirst() {
		SiteSearch.Site site = SiteSearch.find(village(48), LEVEL, BUFFER, rotations(), road(12), 2000).orElseThrow();
		assertEquals(new Pos(4, 65, 1), site.placed().entrance());
	}

	@Test
	void skipsCentreAndBuildings() {
		Village v = village(48);
		Set<Pos> blocked = new HashSet<>();
		for (int x = 3; x <= 5; x++) {
			for (int z = 1; z <= 3; z++) {
				blocked.add(new Pos(x, 64, z));
			}
			for (int z = -3; z <= -1; z++) {
				blocked.add(new Pos(x, 64, z));
			}
		}
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(3, 64, 1), 0, blocked, 2, 0));
		SiteSearch.Site site = SiteSearch.find(v, LEVEL, BUFFER, rotations(), road(12), 2000).orElseThrow();
		assertTrue(site.placed().footprint().stream().noneMatch(p -> p.x() >= 3 && p.x() <= 5));
		assertTrue(site.placed().entrance().x() > 5);
	}

	@Test
	void skipsSitesThatOverlapAnotherVillage() {
		Village own = village(48);
		Set<Pos> network = road(12);
		SiteSearch.Site first = SiteSearch.find(own, LEVEL, BUFFER, rotations(), network, 2000).orElseThrow();
		Village other = new Village(2, "Birchwood", new Pos(500, 65, 500), 2L);
		other.buildings.add(new Building(other.newId(), Building.HOUSE, 1, first.origin(), 0,
			first.placed().footprint(), 2, 0));
		SiteSearch.Site next = SiteSearch.find(own, LEVEL, BUFFER, rotations(), network, 2000, List.of(own, other))
			.orElseThrow();
		assertTrue(columns(next.placed().footprint()).stream().noneMatch(columns(first.placed().footprint())::contains));
	}

	@Test
	void outsideRadiusIsRejected() {
		assertEquals(Optional.empty(), SiteSearch.find(village(3), LEVEL, BUFFER, rotations(), road(10), 2000));
	}

	@Test
	void triesAreCapped() {
		Village v = village(48);
		Set<Pos> network = road(20);
		Village other = new Village(2, "Birchwood", new Pos(500, 65, 500), 2L);
		other.buildings.add(new Building(other.newId(), Building.HOUSE, 1, new Pos(0, 64, -4), 0,
			block(0, 12, -4, 4), 2, 0));
		List<Village> all = List.of(v, other);
		SiteSearch.Site unlimited = SiteSearch.find(v, LEVEL, BUFFER, rotations(), network, 100000, all).orElseThrow();
		int needed = 1;
		while (SiteSearch.find(v, LEVEL, BUFFER, rotations(), network, needed, all).isEmpty()) {
			needed++;
		}
		assertTrue(needed > 20);
		assertEquals(Optional.empty(), SiteSearch.find(v, LEVEL, BUFFER, rotations(), network, needed - 1, all));
		assertEquals(unlimited, SiteSearch.find(v, LEVEL, BUFFER, rotations(), network, needed, all).orElseThrow());
	}

	@Test
	void occupiedPlacesDoNotUseTries() {
		Village v = village(96);
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(0, 64, -4), 0, block(0, 60, -4, 4), 2, 0));
		SiteSearch.Site site = SiteSearch.find(v, LEVEL, BUFFER, rotations(), road(80), 1).orElseThrow();
		assertTrue(site.placed().entrance().x() > 60);
	}

	private static Set<Pos> block(int minX, int maxX, int minZ, int maxZ) {
		Set<Pos> block = new HashSet<>();
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				block.add(new Pos(x, 64, z));
			}
		}
		return block;
	}

	@Test
	void anotherVillageCanPay() {
		Village poor = village(48);
		poor.treasury.withdraw(poor.treasury.balance());
		assertEquals(Optional.empty(),
			SiteSearch.find(poor, poor, LEVEL, BUFFER, rotations(), road(10), 2000, List.of(), new RailNetwork()));
		assertTrue(SiteSearch.find(poor, village(48), LEVEL, BUFFER, rotations(), road(10), 2000, List.of(),
			new RailNetwork()).isPresent());
	}

	@Test
	void deterministic() {
		Set<Pos> network = road(10);
		assertEquals(SiteSearch.find(village(48), LEVEL, BUFFER, rotations(), network, 2000),
			SiteSearch.find(village(48), LEVEL, BUFFER, rotations(), network, 2000));
	}
}
