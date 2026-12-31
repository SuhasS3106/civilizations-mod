package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.Reach;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.Reaches;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

final class LandSpread {
	private static final int[][] LINES = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};

	private record End(String seat, int distance) {
	}

	private record Block(int x, int z) {
		static final int SIDE = 8;

		static Block of(ChunkKey chunk) {
			return new Block(Math.floorDiv(chunk.x(), SIDE), Math.floorDiv(chunk.z(), SIDE));
		}

		ChunkKey centre() {
			return new ChunkKey(x * SIDE + SIDE / 2, z * SIDE + SIDE / 2);
		}
	}

	private final WorldPlanView plan;
	private final Reaches reaches;
	private final Seats seats;
	private final Map<Block, Map<String, Map<Long, Integer>>> reachesByBlock = new HashMap<>();
	private final Map<Long, Optional<String>> nearestSeats = new HashMap<>();
	private final Map<Long, Optional<String>> openSeats = new HashMap<>();
	private final Map<String, Optional<String>> landSeats = new HashMap<>();
	private final Map<String, Map<String, Integer>> landBorders = new HashMap<>();
	private final Map<Long, Boolean> ocean = new HashMap<>();

	LandSpread(WorldPlanView plan, Reaches reaches, Seats seats) {
		this.plan = plan;
		this.reaches = reaches;
		this.seats = seats;
	}

	Optional<String> seat(ChunkKey chunk) {
		Optional<ResourceLand> land = land(chunk);
		return land.isPresent() ? landSeat(land.get()) : openSeat(chunk);
	}

	Optional<ResourceLand> land(ChunkKey chunk) {
		return plan.lands().at(chunk.x(), chunk.z());
	}

	boolean isAnchor(ChunkKey chunk, Realm realm) {
		if (land(chunk).filter(land -> seats.claims().containsKey(land.key())).isPresent()) {
			return true;
		}
		return seatInChunk(chunk).filter(seat -> seats.realmOf(seat).equals(realm)).isPresent();
	}

	Map<String, Integer> border(ResourceLand land) {
		return landBorders.computeIfAbsent(land.key(), key -> {
			Map<String, Integer> sidesBySeat = new HashMap<>();
			for (long packed : land.chunks()) {
				for (ChunkKey side : ChunkKey.unpack(packed).sides()) {
					if (land(side).isEmpty()) {
						openSeat(side).ifPresent(seat -> sidesBySeat.merge(seat, 1, Integer::sum));
					}
				}
			}
			return sidesBySeat;
		});
	}

	private Optional<String> landSeat(ResourceLand land) {
		Optional<String> known = landSeats.get(land.key());
		if (known == null) {
			known = findLandSeat(land);
			landSeats.put(land.key(), known);
		}
		return known;
	}

	private Optional<String> findLandSeat(ResourceLand land) {
		Realm claimant = seats.claims().get(land.key());
		if (claimant != null) {
			Map<String, Integer> own = new HashMap<>(border(land));
			own.keySet().removeIf(seat -> !seats.realmOf(seat).equals(claimant));
			return LongestBorder.of(own, seats).map(LongestBorder::seat).or(() -> Optional.of(land.key()));
		}
		return townIn(land).or(() -> LongestBorder.of(border(land), seats).map(LongestBorder::seat));
	}

	private Optional<String> townIn(ResourceLand land) {
		return seats.planted().stream()
			.filter(seat -> land.chunks().contains(ChunkKey.ofBlock(seat.pad().centreX(), seat.pad().centreZ()).packed()))
			.map(Seat::key)
			.findFirst();
	}

	private Optional<String> openSeat(ChunkKey chunk) {
		long packed = chunk.packed();
		Optional<String> known = openSeats.get(packed);
		if (known == null) {
			known = nearestSeat(chunk).or(() -> gapSeat(chunk));
			openSeats.put(packed, known);
		}
		return known;
	}

	private Optional<String> gapSeat(ChunkKey chunk) {
		End best = null;
		int shortest = Integer.MAX_VALUE;
		for (int[] line : LINES) {
			End ahead = end(chunk, line[0], line[1]);
			End behind = ahead == null ? null : end(chunk, -line[0], -line[1]);
			if (behind == null || !seats.realmOf(ahead.seat()).equals(seats.realmOf(behind.seat()))) {
				continue;
			}
			int length = ahead.distance() + behind.distance();
			if (length < shortest && !crossesOcean(chunk, line, -behind.distance(), ahead.distance())) {
				shortest = length;
				best = behind.distance() <= ahead.distance() ? behind : ahead;
			}
		}
		return Optional.ofNullable(best).map(End::seat);
	}

	private End end(ChunkKey chunk, int dx, int dz) {
		for (int distance = 1; distance <= LandMap.GAP; distance++) {
			Optional<String> seat = nearestSeat(chunk.moved(dx * distance, dz * distance));
			if (seat.isPresent()) {
				return new End(seat.get(), distance);
			}
		}
		return null;
	}

	private boolean crossesOcean(ChunkKey chunk, int[] line, int from, int to) {
		for (int step = from + 1; step < to; step++) {
			if (isOcean(chunk.moved(line[0] * step, line[1] * step))) {
				return true;
			}
		}
		return false;
	}

	private boolean isOcean(ChunkKey chunk) {
		return ocean.computeIfAbsent(chunk.packed(), packed -> plan.sampler().land(chunk) == Land.OCEAN);
	}

	private Optional<String> nearestSeat(ChunkKey chunk) {
		long packed = chunk.packed();
		Optional<String> known = nearestSeats.get(packed);
		if (known == null) {
			known = land(chunk).isPresent() ? Optional.empty() : Reach.owner(packed, reachesNear(chunk));
			nearestSeats.put(packed, known);
		}
		return known;
	}

	private Optional<String> seatInChunk(ChunkKey chunk) {
		long packed = chunk.packed();
		return reachesNear(chunk).entrySet().stream()
			.filter(reach -> reach.getValue().getOrDefault(packed, Integer.MAX_VALUE) == 0)
			.map(Map.Entry::getKey)
			.findFirst();
	}

	private Map<String, Map<Long, Integer>> reachesNear(ChunkKey chunk) {
		return reachesByBlock.computeIfAbsent(Block.of(chunk), block -> {
			ChunkKey centre = block.centre();
			int x = centre.x() << 4;
			int z = centre.z() << 4;
			int radius = (reaches.radius() + Block.SIDE) * 16;
			Map<String, Map<Long, Integer>> near = new HashMap<>();
			for (SettlementSite site : plan.sites().near(x, z, radius)) {
				near.put(site.key().text(), reaches.of(ReachSite.of(site)));
			}
			for (Seat seat : seats.planted()) {
				if (Vec3d.horizontalDistance(seat.pad().centreX(), seat.pad().centreZ(), x, z) <= radius) {
					near.put(seat.key(), reaches.of(seat.place()));
				}
			}
			return near;
		});
	}
}
