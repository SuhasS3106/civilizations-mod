package io.github.suhass3106.civilizations.sim.military.battle.arena;

import io.github.suhass3106.civilizations.sim.military.brain.Look;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReferenceArray;

public final class ArenaGround {
	public static final double SIGHT = 48;
	private static final double EYES = 1.6;
	private static final double LINE_STEP = 0.25;
	private static final double HALF = 0.5;
	private static final double[] COVER_DISTANCES = {2, 5};
	private static final int COVER_DIRECTIONS = 8;
	private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

	private final int width;
	private final int depth;
	private final BitSet walls = new BitSet();
	private final BitSet forest = new BitSet();
	private final byte[] heights;
	private final AtomicReferenceArray<short[]> ways;
	private volatile byte[] exits;
	private boolean flat = true;

	public ArenaGround(int width, int depth) {
		this.ways = new AtomicReferenceArray<>(width * depth);
		this.width = width;
		this.depth = depth;
		this.heights = new byte[width * depth];
	}

	public ArenaGround wall(int fromX, int fromZ, int toX, int toZ) {
		fill(walls, fromX, fromZ, toX, toZ);
		return this;
	}

	public ArenaGround forest(int fromX, int fromZ, int toX, int toZ) {
		fill(forest, fromX, fromZ, toX, toZ);
		return this;
	}

	public ArenaGround height(int fromX, int fromZ, int toX, int toZ, int height) {
		for (int z = fromZ; z <= toZ; z++) {
			for (int x = fromX; x <= toX; x++) {
				heights[z * width + x] = (byte) height;
			}
		}
		flat = false;
		return this;
	}

	private void fill(BitSet cells, int fromX, int fromZ, int toX, int toZ) {
		for (int z = fromZ; z <= toZ; z++) {
			cells.set(z * width + fromX, z * width + toX + 1);
		}
	}

	private int cell(double x, double z) {
		return (int) z * width + (int) x;
	}

	private boolean inside(double x, double z) {
		return x >= 0 && z >= 0 && x < width && z < depth;
	}

	public boolean canStand(double x, double z) {
		return inside(x, z) && !walls.get(cell(x, z));
	}

	public boolean canStep(double x, double z, double toX, double toZ) {
		return canStand(toX, toZ) && height(toX, toZ) - height(x, z) <= 1;
	}

	public boolean isForest(double x, double z) {
		return inside(x, z) && forest.get(cell(x, z));
	}

	public int height(double x, double z) {
		return heights[cell(x, z)];
	}

	public boolean clearLine(double x, double z, double toX, double toZ) {
		if (flat && walls.isEmpty()) {
			return true;
		}
		double from = height(x, z) + EYES;
		double to = height(toX, toZ) + EYES;
		int steps = (int) Math.ceil(Math.hypot(toX - x, toZ - z) / LINE_STEP);
		for (int i = 1; i < steps; i++) {
			double part = (double) i / steps;
			double atX = x + (toX - x) * part;
			double atZ = z + (toZ - z) * part;
			if (!canStand(atX, atZ) || height(atX, atZ) > from + (to - from) * part) {
				return false;
			}
		}
		return true;
	}

	public boolean canWalkStraight(double x, double z, double toX, double toZ) {
		if (flat && walls.isEmpty()) {
			return true;
		}
		int steps = (int) Math.ceil(Math.hypot(toX - x, toZ - z) / LINE_STEP);
		double atX = x;
		double atZ = z;
		for (int i = 1; i <= steps; i++) {
			double nextX = x + (toX - x) * i / steps;
			double nextZ = z + (toZ - z) * i / steps;
			if (!canStep(atX, atZ, nextX, nextZ)) {
				return false;
			}
			atX = nextX;
			atZ = nextZ;
		}
		return true;
	}

	public int nextCell(double x, double z, double toX, double toZ) {
		short[] ways = ways(cell(toX, toZ));
		int from = cell(x, z);
		int best = from;
		int open = exits()[from];
		for (int i = 0; i < SIDES.length; i++) {
			if ((open & 1 << i) != 0) {
				int next = from + SIDES[i][1] * width + SIDES[i][0];
				best = ways[next] < ways[best] ? next : best;
			}
		}
		return best;
	}

	private byte[] exits() {
		byte[] known = exits;
		if (known == null) {
			known = new byte[heights.length];
			for (int cell = 0; cell < known.length; cell++) {
				for (int i = 0; i < SIDES.length; i++) {
					if (canCross(cell, SIDES[i][0], SIDES[i][1])) {
						known[cell] |= (byte) (1 << i);
					}
				}
			}
			exits = known;
		}
		return known;
	}

	public double middleX(int cell) {
		return cell % width + HALF;
	}

	public double middleZ(int cell) {
		return cell / width + HALF;
	}

	private short[] ways(int target) {
		short[] known = ways.get(target);
		if (known == null) {
			known = search(target);
			ways.set(target, known);
		}
		return known;
	}

	private short[] search(int target) {
		short[] found = new short[heights.length];
		Arrays.fill(found, Short.MAX_VALUE);
		int[] queue = new int[heights.length];
		byte[] open = exits();
		int end = 1;
		queue[0] = target;
		found[target] = 0;
		for (int i = 0; i < end; i++) {
			int cell = queue[i];
			for (int side = 0; side < SIDES.length; side++) {
				int x = cell % width - SIDES[side][0];
				int z = cell / width - SIDES[side][1];
				int from = z * width + x;
				if (x >= 0 && z >= 0 && x < width && z < depth && found[from] == Short.MAX_VALUE
						&& (open[from] & 1 << side) != 0) {
					found[from] = (short) (found[cell] + 1);
					queue[end++] = from;
				}
			}
		}
		return found;
	}

	private boolean canCross(int from, int sideX, int sideZ) {
		double x = middleX(from);
		double z = middleZ(from);
		return !walls.get(from) && canStep(x, z, x + sideX, z + sideZ)
			&& (sideX == 0 || sideZ == 0 || canStep(x, z, x + sideX, z) && canStep(x, z, x, z + sideZ));
	}

	public Optional<Look.Place> coverNear(double x, double z, double dangerX, double dangerZ) {
		if (flat && walls.isEmpty()) {
			return Optional.empty();
		}
		for (double distance : COVER_DISTANCES) {
			for (int i = 0; i < COVER_DIRECTIONS; i++) {
				double angle = 2 * Math.PI * i / COVER_DIRECTIONS;
				double atX = x + Math.cos(angle) * distance;
				double atZ = z + Math.sin(angle) * distance;
				if (canStand(atX, atZ) && !clearLine(atX, atZ, dangerX, dangerZ)) {
					return Optional.of(new Look.Place(atX, atZ));
				}
			}
		}
		return Optional.empty();
	}

	public boolean sees(double x, double z, double toX, double toZ) {
		double sight = isForest(x, z) || isForest(toX, toZ) ? SIGHT / 2 : SIGHT;
		return Math.hypot(toX - x, toZ - z) <= sight && clearLine(x, z, toX, toZ);
	}
}
