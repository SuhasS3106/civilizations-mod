package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.zip.GZIPInputStream;

final class RecordedLand implements TerrainProbe {
	private static final String FILE = "/rail/recorded-land.gz";
	private static final int HALF = 2048;
	private static final int STEP = 4;
	private static final int SIZE = 2 * HALF / STEP;
	private static final int OCEAN = 1;
	private static final int RIVER = 2;
	private static final int EDGE = 350;
	private static final int DRY_IN_FRONT = 64;
	private static final int DRY_ASIDE = 20;

	private final short[] heights = new short[SIZE * SIZE];
	private final byte[] water = new byte[SIZE * SIZE];
	private int southEnd = -HALF;

	static RecordedLand read() throws IOException {
		RecordedLand land = new RecordedLand();
		try (DataInputStream in = new DataInputStream(new GZIPInputStream(RecordedLand.class.getResourceAsStream(FILE)))) {
			for (int cell = 0; cell < SIZE * SIZE; cell++) {
				land.heights[cell] = in.readShort();
				land.water[cell] = in.readByte();
				land.southEnd = cell / SIZE * STEP - HALF;
			}
		} catch (EOFException endOfTheRecording) {
			return land;
		}
		return land;
	}

	private static int cell(int x, int z) {
		int column = Math.clamp(Math.floorDiv(x + HALF, STEP), 0, SIZE - 1);
		int row = Math.clamp(Math.floorDiv(z + HALF, STEP), 0, SIZE - 1);
		return row * SIZE + column;
	}

	@Override
	public int groundY(int x, int z) {
		double alongX = Math.floorMod(x, STEP) / (double) STEP;
		double alongZ = Math.floorMod(z, STEP) / (double) STEP;
		double north = heights[cell(x, z)] * (1 - alongX) + heights[cell(x + STEP, z)] * alongX;
		double south = heights[cell(x, z + STEP)] * (1 - alongX) + heights[cell(x + STEP, z + STEP)] * alongX;
		return (int) Math.round(north * (1 - alongZ) + south * alongZ);
	}

	@Override
	public boolean ocean(int x, int z) {
		return (water[cell(x, z)] & OCEAN) != 0;
	}

	@Override
	public boolean river(int x, int z) {
		return (water[cell(x, z)] & RIVER) != 0;
	}

	LineBrief brief(Random random, int tracks) {
		while (true) {
			int x = random.nextInt(EDGE - HALF, HALF - EDGE);
			int z = random.nextInt(EDGE - HALF, southEnd - EDGE);
			double angle = random.nextDouble() * 2 * Math.PI;
			int distance = random.nextInt(300, 1200);
			int toX = x + (int) (distance * Math.cos(angle));
			int toZ = z + (int) (distance * Math.sin(angle));
			CardinalDir out = CardinalDir.values()[random.nextInt(4)];
			CardinalDir in = CardinalDir.values()[random.nextInt(4)];
			if (isInside(toX, toZ) && isDry(x, z, out) && isDry(toX, toZ, in)) {
				return new LineBrief(station(x, z, out), station(toX, toZ, in), this, Set.of(), 16, tracks,
					random.nextBoolean() ? 1 : -1, LineCrossings.NONE);
			}
		}
	}

	private boolean isInside(int x, int z) {
		return Math.abs(x) < HALF - EDGE && z > EDGE - HALF && z < southEnd - EDGE;
	}

	private JunctionSpec station(int x, int z, CardinalDir outward) {
		return new JunctionSpec(new Vec3d(x + 0.5, groundY(x, z), z + 0.5), outward);
	}

	private boolean isDry(int x, int z, CardinalDir out) {
		return IntStream.rangeClosed(0, DRY_IN_FRONT).allMatch(ahead -> IntStream.rangeClosed(-DRY_ASIDE, DRY_ASIDE)
			.map(aside -> cell(x + out.dx() * ahead + out.dz() * aside, z + out.dz() * ahead + out.dx() * aside))
			.allMatch(cell -> water[cell] == 0));
	}
}
