package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.Direction;

public final class ScaffoldPlan {
	private static final int REFRESH_TICKS = 40;
	private static final int ELEVATED_ABOVE_GROUND = 2;
	private static final Map<Integer, Cached> CACHE = new HashMap<>();

	private final double reach;
	private final Set<Pos> futureWork = new HashSet<>();
	private final Map<Pos, Integer> highestWork = new HashMap<>();
	private final Map<Pos, Integer> buildingGround = new HashMap<>();
	private final List<Pos> elevatedWork = new ArrayList<>();
	private Set<Pos> retiredMemoFor = Set.of();
	private Set<Pos> retiredMemo;

	private record Cached(Village village, long tick, int signature, ScaffoldPlan plan) {
	}

	private ScaffoldPlan(Village village, double reach) {
		this.reach = reach;
		for (Building b : village.buildings) {
			addFootprint(b);
		}
		for (ConstructionJob job : village.constructionQueue) {
			addFootprint(job.target);
		}
		for (WorkItem item : village.backlog) {
			addWork(item.pos());
		}
		for (ConstructionJob job : village.constructionQueue) {
			for (WorkItem item : job.items().subList(job.nextIndex(), job.items().size())) {
				addWork(item.pos());
			}
		}
	}

	public static void clear() {
		CACHE.clear();
	}

	public static ScaffoldPlan current(long tick, Village village, double reach) {
		int signature = signature(village);
		Cached cached = CACHE.get(village.id);
		if (cached != null && cached.village == village && cached.signature == signature
				&& tick - cached.tick < REFRESH_TICKS && cached.plan.reach == reach) {
			return cached.plan;
		}
		ScaffoldPlan plan = new ScaffoldPlan(village, reach);
		CACHE.put(village.id, new Cached(village, tick, signature, plan));
		return plan;
	}

	private static int signature(Village village) {
		int queued = 0;
		for (ConstructionJob job : village.constructionQueue) {
			queued = 31 * queued + Objects.hash(job.id, job.nextIndex());
		}
		return Objects.hash(village.backlog.size(), village.buildings.size(), queued, village.scaffolding.hashCode());
	}

	private void addFootprint(Building building) {
		for (Pos p : building.footprint()) {
			buildingGround.merge(column(p.x(), p.z()), building.origin().y(), Math::min);
		}
	}

	private void addWork(Pos pos) {
		if (!futureWork.add(pos)) {
			return;
		}
		highestWork.merge(column(pos.x(), pos.z()), pos.y(), Math::max);
		Integer ground = buildingGround.get(column(pos.x(), pos.z()));
		if (ground != null && pos.y() >= ground + ELEVATED_ABOVE_GROUND) {
			elevatedWork.add(pos);
		}
	}

	private static Pos column(int x, int z) {
		return new Pos(x, 0, z);
	}

	public boolean isFutureWork(Pos pos) {
		return futureWork.contains(pos);
	}

	public boolean insideFootprint(int x, int z) {
		return buildingGround.containsKey(column(x, z));
	}

	public boolean blocksWork(int x, int z, int baseY) {
		Integer highest = highestWork.get(column(x, z));
		return highest != null && highest >= baseY;
	}

	public boolean aboveBuilding(int x, int z, int y) {
		Integer ground = buildingGround.get(column(x, z));
		return ground != null && y > ground + 1;
	}

	public int coverage(int x, int z, int minY) {
		int covered = 0;
		for (Pos p : elevatedWork) {
			if (p.y() >= minY && servesFrom(p, x, z)) {
				covered++;
			}
		}
		return covered;
	}

	private boolean servesFrom(Pos work, int x, int z) {
		return within(work, x, z, reach);
	}

	private static boolean within(Pos work, int x, int z, double distance) {
		double dx = work.x() - x;
		double dz = work.z() - z;
		return dx * dx + dz * dz <= distance * distance;
	}

	public Set<Pos> retired(Set<Pos> scaffolding) {
		if (retiredMemo == null || !retiredMemoFor.equals(scaffolding)) {
			retiredMemoFor = Set.copyOf(scaffolding);
			retiredMemo = Set.copyOf(findRetired(scaffolding));
		}
		return retiredMemo;
	}

	private Set<Pos> findRetired(Set<Pos> scaffolding) {
		Set<Pos> retired = new HashSet<>();
		for (Set<Pos> structure : structures(scaffolding)) {
			if (!stillNeeded(structure)) {
				retired.addAll(structure);
			}
		}
		return retired;
	}

	public static List<Set<Pos>> structures(Set<Pos> scaffolding) {
		List<Set<Pos>> structures = new ArrayList<>();
		Set<Pos> seen = new HashSet<>();
		for (Pos start : scaffolding) {
			if (!seen.contains(start)) {
				structures.add(connected(start, scaffolding, seen));
			}
		}
		return structures;
	}

	private static Set<Pos> connected(Pos start, Set<Pos> scaffolding, Set<Pos> seen) {
		Set<Pos> component = new HashSet<>();
		ArrayDeque<Pos> frontier = new ArrayDeque<>();
		frontier.add(start);
		seen.add(start);
		while (!frontier.isEmpty()) {
			Pos cell = frontier.poll();
			component.add(cell);
			for (Direction dir : Direction.values()) {
				Pos next = new Pos(cell.x() + dir.getStepX(), cell.y() + dir.getStepY(), cell.z() + dir.getStepZ());
				if (scaffolding.contains(next) && seen.add(next)) {
					frontier.add(next);
				}
			}
		}
		return component;
	}

	private boolean stillNeeded(Set<Pos> component) {
		int minY = Integer.MAX_VALUE;
		Set<Pos> columns = new HashSet<>();
		for (Pos p : component) {
			minY = Math.min(minY, p.y());
			columns.add(column(p.x(), p.z()));
		}
		for (Pos work : elevatedWork) {
			if (work.y() < minY) {
				continue;
			}
			for (Pos c : columns) {
				if (within(work, c.x(), c.z(), RoofAccess.RANGE)) {
					return true;
				}
			}
		}
		return false;
	}
}
