package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SettlementSitesTest {
	private static final long SEED = 42;

	private static List<SettlementSite> cells(SettlementSites sites, int from, int to) {
		List<SettlementSite> all = new ArrayList<>();
		for (int cellX = from; cellX <= to; cellX++) {
			for (int cellZ = from; cellZ <= to; cellZ++) {
				all.addAll(sites.inCell(cellX, cellZ));
			}
		}
		return all;
	}

	private static double distance(SettlementSite a, SettlementSite b) {
		return Math.hypot(a.x() - b.x(), a.z() - b.z());
	}

	@Test
	void planDoesNotDependOnOrder() {
		SettlementSites first = new SettlementSites(SEED, new FakeSampler());
		SettlementSites second = new SettlementSites(SEED, new FakeSampler());
		List<SettlementSite> a = first.inCell(0, 0);
		List<SettlementSite> b = first.inCell(1, 0);
		List<SettlementSite> c = first.inCell(0, 1);
		assertEquals(c, second.inCell(0, 1));
		assertEquals(b, second.inCell(1, 0));
		assertEquals(a, second.inCell(0, 0));
		assertFalse(a.isEmpty());
	}

	@Test
	void threadsGetTheSamePlan() {
		SettlementSites shared = new SettlementSites(SEED, new FakeSampler());
		List<SettlementSite> expected = new SettlementSites(SEED, new FakeSampler()).inCell(2, -1);
		assertTrue(IntStream.range(0, 64).parallel().allMatch(i -> shared.inCell(2, -1).equals(expected)));
	}

	@Test
	void nearestAgreesWithAFullSearch() {
		SettlementSites sites = new SettlementSites(SEED, new FakeSampler());
		for (int[] at : new int[][] {{0, 0}, {1500, -20}, {-700, 900}, {3000, 3000}}) {
			for (boolean capital : new boolean[] {true, false}) {
				SettlementSite expected = cells(sites, -4, 5).stream().filter(site -> site.capital() == capital)
					.min(Comparator.comparingDouble(site -> Math.hypot(site.x() - at[0], site.z() - at[1]))).orElseThrow();
				assertEquals(expected, sites.nearest(at[0], at[1], 6, site -> site.capital() == capital).orElseThrow());
			}
		}
	}

	@Test
	void nearestFindsNothingInAnOcean() {
		SettlementSites sites = new SettlementSites(SEED, new FakeSampler().land((x, z) -> Land.OCEAN));
		assertTrue(sites.nearest(0, 0, 2, site -> true).isEmpty());
	}

	@Test
	void aCellReadsFewHeights() {
		Set<Long> columns = ConcurrentHashMap.newKeySet();
		new SettlementSites(SEED, new FakeSampler().height((x, z) -> {
			assertEquals(0, Math.floorMod(x, 16) + Math.floorMod(z, 16));
			columns.add((long) x << 32 | z & 0xFFFFFFFFL);
			return 70;
		})).inCell(0, 0);
		assertTrue(columns.size() <= 900, "columns " + columns.size());
	}

	@Test
	void worldSeedChangesThePlan() {
		assertFalse(new SettlementSites(1, new FakeSampler()).inCell(0, 0)
			.equals(new SettlementSites(2, new FakeSampler()).inCell(0, 0)));
	}

	@Test
	void sitesAreFarApart() {
		List<SettlementSite> all = cells(new SettlementSites(SEED, new FakeSampler()), -3, 3);
		for (int i = 0; i < all.size(); i++) {
			for (int j = i + 1; j < all.size(); j++) {
				assertTrue(distance(all.get(i), all.get(j)) >= 400, all.get(i) + " " + all.get(j));
			}
		}
	}

	@Test
	void cellHasOneCapitalAndFourOrFiveVillages() {
		SettlementSites sites = new SettlementSites(SEED, new FakeSampler());
		HashSet<Integer> villageCounts = new HashSet<>();
		for (int cellX = -3; cellX <= 3; cellX++) {
			for (int cellZ = -3; cellZ <= 3; cellZ++) {
				List<SettlementSite> cell = sites.inCell(cellX, cellZ);
				assertEquals(1, cell.stream().filter(SettlementSite::capital).count());
				assertTrue(cell.getFirst().capital());
				for (int i = 0; i < cell.size(); i++) {
					assertEquals(new SiteKey(cellX, cellZ, i), cell.get(i).key());
					assertEquals(cellX, Math.floorDiv(cell.get(i).x(), SettlementSites.CELL));
					assertEquals(cellZ, Math.floorDiv(cell.get(i).z(), SettlementSites.CELL));
				}
				villageCounts.add(cell.size() - 1);
			}
		}
		assertEquals(new HashSet<>(List.of(4, 5)), villageCounts);
	}

	@Test
	void capitalIsNearTheCellCentre() {
		SettlementSite capital = new SettlementSites(SEED, new FakeSampler()).inCell(0, 0).getFirst();
		assertTrue(Math.abs(capital.x() - 768) <= 56 && Math.abs(capital.z() - 768) <= 56, capital.toString());
	}

	@Test
	void oceanCellHasNoSettlement() {
		SettlementSites sites = new SettlementSites(SEED,
			new FakeSampler().land((x, z) -> x < 1536 ? Land.OCEAN : Land.FARMLAND));
		assertEquals(List.of(), sites.inCell(0, 0));
		assertFalse(sites.inCell(1, 0).isEmpty());
	}

	@Test
	void coastWithTooMuchOceanIsRefused() {
		SettlementSites sites = new SettlementSites(SEED,
			new FakeSampler().land((x, z) -> Math.floorMod(x, 8) == 0 ? Land.FARMLAND : Land.OCEAN));
		assertEquals(List.of(), cells(sites, -2, 2));
	}

	@Test
	void cellWithOnePossibleSlotHasNoKingdom() {
		SettlementSites sites = new SettlementSites(SEED,
			new FakeSampler().land((x, z) -> x < 512 && z < 512 ? Land.FARMLAND : Land.FOREST));
		assertEquals(List.of(), sites.inCell(0, 0));
	}

	@Test
	void flatterPositionIsPreferred() {
		SettlementSites sites = new SettlementSites(SEED,
			new FakeSampler().height((x, z) -> Math.floorMod(x, 512) < 256 ? Math.floorMod(x, 97) : 70));
		List<SettlementSite> all = cells(sites, -3, 3);
		long flat = all.stream().filter(s -> Math.floorMod(s.x(), 512) >= 256).count();
		assertTrue(flat >= all.size() * 0.85, flat + " of " + all.size());
	}

	@Test
	void surfaceIsAboveTheSea() {
		SettlementSites sites = new SettlementSites(SEED, new FakeSampler().height((x, z) -> 50));
		assertTrue(sites.inCell(0, 0).stream().allMatch(s -> s.surfaceY() == 65));
	}

	@Test
	void surfaceIsTheMedianOfTheGround() {
		SettlementSites sites = new SettlementSites(SEED, new FakeSampler().height((x, z) -> x % 5 == 0 ? 200 : 80));
		assertTrue(sites.inCell(0, 0).stream().allMatch(s -> s.surfaceY() == 80));
	}

	@Test
	void nearFindsSitesAcrossCells() {
		SettlementSites sites = new SettlementSites(SEED, new FakeSampler());
		List<SettlementSite> expected = cells(sites, -2, 1).stream()
			.filter(s -> Math.hypot(s.x(), s.z()) <= 1200).toList();
		assertEquals(new HashSet<>(expected), new HashSet<>(sites.near(0, 0, 1200)));
		assertEquals(expected.size(), sites.near(0, 0, 1200).size());
		assertTrue(expected.size() > 4);
	}

	@Test
	void keyTextRoundTrips() {
		SiteKey key = new SiteKey(-3, 12, 4);
		assertEquals("s:-3:12:4", key.text());
		assertEquals(key, SiteKey.parse(key.text()));
		assertThrows(IllegalArgumentException.class, () -> SiteKey.parse("v:1:2:3"));
	}
}
