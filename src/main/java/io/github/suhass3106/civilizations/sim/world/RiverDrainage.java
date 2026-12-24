package io.github.suhass3106.civilizations.sim.world;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class RiverDrainage {
	public interface LandGrid {
		Land at(int cellX, int cellZ);
	}

	public static final int TILE_CELLS = 64;
	public static final byte STILL = (byte) 255;
	public static final int REACH_CELLS = 768;

	private static final int ANGLES = 255;
	private static final int STRAIGHT = 10;
	private static final int DIAGONAL = 14;
	private static final int SMOOTH_CELLS = 4;
	private static final double SAME_ARM = 1.5;
	private static final double LEAST_SLOPE = 0.05;
	private static final int[] DX = {1, -1, 0, 0, 1, 1, -1, -1};
	private static final int[] DZ = {0, 0, 1, -1, 1, -1, 1, -1};

	private record Cell(int x, int z) {
		Cell neighbour(int side) {
			return new Cell(x + DX[side], z + DZ[side]);
		}
	}

	private record Reached(Cell cell, int distance) {
	}

	private record Network(Set<Cell> river, Set<Cell> mouths) {
	}

	private final LandGrid lands;

	public RiverDrainage(LandGrid lands) {
		this.lands = lands;
	}

	public byte[] tile(int tileX, int tileZ) {
		int firstX = tileX * TILE_CELLS;
		int firstZ = tileZ * TILE_CELLS;
		byte[] angles = new byte[TILE_CELLS * TILE_CELLS];
		Arrays.fill(angles, STILL);
		Map<Cell, Integer> distances = distances(explore(firstX, firstZ));
		if (distances.isEmpty()) {
			return angles;
		}
		for (int z = 0; z < TILE_CELLS; z++) {
			for (int x = 0; x < TILE_CELLS; x++) {
				Cell cell = new Cell(firstX + x, firstZ + z);
				Integer distance = distances.get(cell);
				if (distance != null && distance > 0) {
					angles[z * TILE_CELLS + x] = encode(downstream(cell, distance, distances));
				}
			}
		}
		return angles;
	}

	public static byte encode(double angle) {
		return (byte) Math.floorMod(Math.round(angle / (2 * Math.PI) * ANGLES), ANGLES);
	}

	public static double decode(byte encoded) {
		return Byte.toUnsignedInt(encoded) * 2 * Math.PI / ANGLES;
	}

	private Network explore(int firstX, int firstZ) {
		Set<Cell> river = new HashSet<>();
		Set<Cell> mouths = new HashSet<>();
		ArrayDeque<Reached> frontier = new ArrayDeque<>();
		for (int z = firstZ - SMOOTH_CELLS; z < firstZ + TILE_CELLS + SMOOTH_CELLS; z++) {
			for (int x = firstX - SMOOTH_CELLS; x < firstX + TILE_CELLS + SMOOTH_CELLS; x++) {
				Cell cell = new Cell(x, z);
				if (land(cell) == Land.RIVER) {
					river.add(cell);
					frontier.add(new Reached(cell, 0));
				}
			}
		}
		while (!frontier.isEmpty()) {
			Reached next = frontier.poll();
			if (next.distance() == REACH_CELLS) {
				continue;
			}
			for (int side = 0; side < DX.length; side++) {
				Cell neighbour = next.cell().neighbour(side);
				if (river.contains(neighbour)) {
					continue;
				}
				Land land = land(neighbour);
				if (land == Land.OCEAN) {
					mouths.add(neighbour);
				} else if (land == Land.RIVER) {
					river.add(neighbour);
					frontier.add(new Reached(neighbour, next.distance() + 1));
				}
			}
		}
		return new Network(river, mouths);
	}

	private static Map<Cell, Integer> distances(Network network) {
		Map<Cell, Integer> distances = new HashMap<>();
		PriorityQueue<Reached> queue = new PriorityQueue<>(Comparator.comparingInt(Reached::distance));
		for (Cell mouth : network.mouths()) {
			distances.put(mouth, 0);
			queue.add(new Reached(mouth, 0));
		}
		while (!queue.isEmpty()) {
			Reached next = queue.poll();
			if (next.distance() > distances.get(next.cell())) {
				continue;
			}
			for (int side = 0; side < DX.length; side++) {
				Cell neighbour = next.cell().neighbour(side);
				int distance = next.distance() + (DX[side] == 0 || DZ[side] == 0 ? STRAIGHT : DIAGONAL);
				if (distance <= REACH_CELLS * STRAIGHT && network.river().contains(neighbour)
						&& distance < distances.getOrDefault(neighbour, Integer.MAX_VALUE)) {
					distances.put(neighbour, distance);
					queue.add(new Reached(neighbour, distance));
				}
			}
		}
		return distances;
	}

	private static double downstream(Cell cell, int distance, Map<Cell, Integer> distances) {
		double slopeX = 0;
		double slopeZ = 0;
		int counted = 0;
		for (int dz = -SMOOTH_CELLS; dz <= SMOOTH_CELLS; dz++) {
			for (int dx = -SMOOTH_CELLS; dx <= SMOOTH_CELLS; dx++) {
				Integer near = distances.get(new Cell(cell.x() + dx, cell.z() + dz));
				double length = Math.hypot(dx, dz) * STRAIGHT;
				if (near == null || length == 0 || Math.abs(near - distance) > length * SAME_ARM) {
					continue;
				}
				double fall = (distance - near) / length;
				slopeX += fall * dx * STRAIGHT / length;
				slopeZ += fall * dz * STRAIGHT / length;
				counted++;
			}
		}
		if (Math.hypot(slopeX, slopeZ) < LEAST_SLOPE * counted || counted == 0) {
			return steepest(cell, distances);
		}
		return Math.atan2(slopeZ, slopeX);
	}

	private static double steepest(Cell cell, Map<Cell, Integer> distances) {
		int best = 0;
		int lowest = Integer.MAX_VALUE;
		for (int side = 0; side < DX.length; side++) {
			int near = distances.getOrDefault(cell.neighbour(side), Integer.MAX_VALUE);
			if (near < lowest) {
				lowest = near;
				best = side;
			}
		}
		return Math.atan2(DZ[best], DX[best]);
	}

	private Land land(Cell cell) {
		return lands.at(cell.x(), cell.z());
	}
}
