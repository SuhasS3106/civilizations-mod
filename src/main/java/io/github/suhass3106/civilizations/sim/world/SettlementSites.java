package io.github.suhass3106.civilizations.sim.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

public final class SettlementSites {
	public static final int CELL = 1536;

	private static final int SLOT = 512;
	private static final int SLOTS_ACROSS = CELL / SLOT;
	private static final int JITTER = 56;
	private static final int CANDIDATES = 4;
	private static final int GRID_HALF = 112;
	private static final int GRID_STEP = 28;
	private static final int GRID_POINTS = 81;
	private static final int MAX_OCEAN_POINTS = GRID_POINTS / 4;
	private static final int HEIGHT_GRID = 16;
	private static final int HEIGHT_HALF = 96;
	private static final int HEIGHT_STEP = 48;
	private static final int HEIGHT_POINTS = 25;
	private static final int MIN_SITES = 2;
	private static final int MIN_VILLAGES = 4;

	private final long worldSeed;
	private final WorldSampler sampler;
	private final Map<Cell, List<SettlementSite>> cells = new ConcurrentHashMap<>();

	private record Cell(int x, int z) {
	}

	private record Ground(int x, int z, int surfaceY, long roughness) {
	}

	public SettlementSites(long worldSeed, WorldSampler sampler) {
		this.worldSeed = worldSeed;
		this.sampler = sampler;
	}

	public List<SettlementSite> inCell(int cellX, int cellZ) {
		return cells.computeIfAbsent(new Cell(cellX, cellZ), this::select);
	}

	public List<SettlementSite> near(int x, int z, int radius) {
		List<SettlementSite> found = new ArrayList<>();
		for (int cellX = Math.floorDiv(x - radius, CELL); cellX <= Math.floorDiv(x + radius, CELL); cellX++) {
			for (int cellZ = Math.floorDiv(z - radius, CELL); cellZ <= Math.floorDiv(z + radius, CELL); cellZ++) {
				if (cellDistance(cellX, cellZ, x, z) > radius) {
					continue;
				}
				for (SettlementSite site : inCell(cellX, cellZ)) {
					if (distance(site, x, z) <= radius) {
						found.add(site);
					}
				}
			}
		}
		return found;
	}

	public Optional<SettlementSite> nearest(int x, int z, int maxCells, Predicate<SettlementSite> wanted) {
		int centreX = Math.floorDiv(x, CELL);
		int centreZ = Math.floorDiv(z, CELL);
		SettlementSite best = null;
		double bestDist = Double.POSITIVE_INFINITY;
		for (int ring = 0; ring <= maxCells && (best == null || bestDist > (ring - 1) * CELL); ring++) {
			for (int cellX = centreX - ring; cellX <= centreX + ring; cellX++) {
				int step = Math.abs(cellX - centreX) == ring ? 1 : Math.max(1, 2 * ring);
				for (int cellZ = centreZ - ring; cellZ <= centreZ + ring; cellZ += step) {
					if (best != null && cellDistance(cellX, cellZ, x, z) >= bestDist) {
						continue;
					}
					for (SettlementSite site : inCell(cellX, cellZ)) {
						double d = distance(site, x, z);
						if (wanted.test(site) && d < bestDist) {
							best = site;
							bestDist = d;
						}
					}
				}
			}
		}
		return Optional.ofNullable(best);
	}

	private static double cellDistance(int cellX, int cellZ, int x, int z) {
		int minX = cellX * CELL;
		int minZ = cellZ * CELL;
		int dx = x - Math.clamp(x, minX, minX + CELL - 1);
		int dz = z - Math.clamp(z, minZ, minZ + CELL - 1);
		return Math.hypot(dx, dz);
	}

	private static double distance(SettlementSite site, int x, int z) {
		return Math.hypot(site.x() - x, site.z() - z);
	}

	private List<SettlementSite> select(Cell cell) {
		SplittableRandom random = new SplittableRandom(cellSeed(cell));
		java.util.Map<Long, Integer> heightCache = new java.util.HashMap<>();
		List<Ground> possible = new ArrayList<>();
		for (int slot = 0; slot < SLOTS_ACROSS * SLOTS_ACROSS; slot++) {
			int slotX = cell.x() * CELL + slot % SLOTS_ACROSS * SLOT + SLOT / 2;
			int slotZ = cell.z() * CELL + slot / SLOTS_ACROSS * SLOT + SLOT / 2;
			flattest(slotX, slotZ, random.split(), heightCache).ifPresent(possible::add);
		}
		if (possible.size() < MIN_SITES) {
			return List.of();
		}
		int centreX = cell.x() * CELL + CELL / 2;
		int centreZ = cell.z() * CELL + CELL / 2;
		Ground capital = possible.stream()
			.min(Comparator.comparingDouble(g -> Math.hypot(g.x() - centreX, g.z() - centreZ)))
			.orElseThrow();
		possible.remove(capital);
		shuffle(possible, random);
		int villages = Math.min(possible.size(), MIN_VILLAGES + random.nextInt(2));
		List<SettlementSite> sites = new ArrayList<>();
		sites.add(site(cell, 0, capital, random));
		for (int i = 0; i < villages; i++) {
			sites.add(site(cell, i + 1, possible.get(i), random));
		}
		return List.copyOf(sites);
	}

	private SettlementSite site(Cell cell, int index, Ground ground, SplittableRandom random) {
		return new SettlementSite(new SiteKey(cell.x(), cell.z(), index), index == 0, ground.x(), ground.z(),
			ground.surfaceY(), sampler.biome(ground.x(), ground.z()), random.nextLong());
	}

	private Optional<Ground> flattest(int slotX, int slotZ, SplittableRandom random,
			java.util.Map<Long, Integer> heightCache) {
		Ground best = null;
		for (int i = 0; i < CANDIDATES; i++) {
			int x = slotX + random.nextInt(-JITTER, JITTER + 1);
			int z = slotZ + random.nextInt(-JITTER, JITTER + 1);
			if (!possible(x, z)) {
				continue;
			}
			Ground ground = ground(x, z, heightCache);
			if (best == null || ground.roughness() < best.roughness()) {
				best = ground;
			}
		}
		return Optional.ofNullable(best);
	}

	private boolean possible(int x, int z) {
		if (sampler.land(x, z) != Land.FARMLAND) {
			return false;
		}
		int stepsAcross = (GRID_HALF * 2) / GRID_STEP + 1;
		int remaining = stepsAcross * stepsAcross;
		int ocean = 0;
		for (int dx = -GRID_HALF; dx <= GRID_HALF; dx += GRID_STEP) {
			for (int dz = -GRID_HALF; dz <= GRID_HALF; dz += GRID_STEP) {
				remaining--;
				if (sampler.land(x + dx, z + dz) == Land.OCEAN) {
					ocean++;
					if (ocean > MAX_OCEAN_POINTS) {
						return false;
					}
				} else if (ocean + remaining <= MAX_OCEAN_POINTS) {
					return true;
				}
			}
		}
		return ocean <= MAX_OCEAN_POINTS;
	}

	private Ground ground(int x, int z, java.util.Map<Long, Integer> heightCache) {
		int[] heights = new int[HEIGHT_POINTS];
		int count = 0;
		int nearX = Math.floorDiv(x, HEIGHT_GRID) * HEIGHT_GRID;
		int nearZ = Math.floorDiv(z, HEIGHT_GRID) * HEIGHT_GRID;
		for (int dx = -HEIGHT_HALF; dx <= HEIGHT_HALF; dx += HEIGHT_STEP) {
			for (int dz = -HEIGHT_HALF; dz <= HEIGHT_HALF; dz += HEIGHT_STEP) {
				int hx = nearX + dx;
				int hz = nearZ + dz;
				long key = ((long) hx << 32) | (hz & 0xFFFFFFFFL);
				heights[count++] = heightCache.computeIfAbsent(key, k -> sampler.naturalY(hx, hz));
			}
		}
		Arrays.sort(heights);
		int median = heights[HEIGHT_POINTS / 2];
		long roughness = Arrays.stream(heights).mapToLong(y -> Math.abs(y - median)).sum();
		return new Ground(x, z, Math.max(median, sampler.seaLevel() + 2), roughness);
	}

	private long cellSeed(Cell cell) {
		long mixed = new SplittableRandom(worldSeed).nextLong() + cell.x() * 0x9E3779B97F4A7C15L;
		return new SplittableRandom(mixed).nextLong() + cell.z() * 0xC2B2AE3D27D4EB4FL;
	}

	private static void shuffle(List<Ground> list, SplittableRandom random) {
		for (int i = list.size() - 1; i > 0; i--) {
			int other = random.nextInt(i + 1);
			Ground moved = list.get(i);
			list.set(i, list.get(other));
			list.set(other, moved);
		}
	}
}
