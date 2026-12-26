package io.github.suhass3106.civilizations.tools.brain;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaGround;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup;
import io.github.suhass3106.civilizations.sim.military.battle.arena.ArenaSetup.Start;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

public final class RandomBattles {
	private static final int SIZE = 48;
	private static final int LONGEST = 1200;
	private static final double OPEN_PART = 0.25;
	private static final double RANK_DEPTH = 4;
	private static final double SPACING = 1;
	private static final int RANK = 3;
	private static final double LOOSE = 0.4;
	private static final CombatValues GAME_SWORD = combat(6, 20, 2.5, 7, true);
	private static final CombatValues GAME_BOW = combat(5, 40, 16, 3, false);
	private static final int GAME_AMMUNITION = 16;
	private static final double GAME_SPEED = 0.25;
	private static final int STRIP = 5;

	private RandomBattles() {
	}

	private static int whole(SplittableRandom random, int least, int most) {
		return random.nextInt(least, most + 1);
	}

	private static int edge(int cell) {
		return Math.min(SIZE - 1, cell);
	}

	private static boolean isStart(int x, int half) {
		int left = SIZE / 2 - half;
		int right = SIZE / 2 + half;
		return x >= left - STRIP && x <= left + 1 || x >= right - 1 && x <= right + STRIP;
	}

	private static ArenaGround ground(SplittableRandom random, int half) {
		ArenaGround ground = new ArenaGround(SIZE, SIZE);
		if (random.nextDouble() < OPEN_PART) {
			return ground;
		}
		for (int hills = whole(random, 0, 3); hills > 0; hills--) {
			int x = whole(random, 0, SIZE - 8);
			int z = whole(random, 0, SIZE - 8);
			int width = whole(random, 4, 12);
			int depth = whole(random, 4, 12);
			hill(ground, half, x, z, x + width, z + depth, 1);
			hill(ground, half, x + 2, z + 2, x + width - 2, z + depth - 2, 2);
		}
		for (int walls = whole(random, 2, 8); walls > 0; walls--) {
			int x = whole(random, 0, SIZE - 1);
			int z = whole(random, 0, SIZE - 1);
			int length = whole(random, 2, 10);
			boolean across = random.nextBoolean();
			for (int i = 0; i <= length; i++) {
				int atX = edge(across ? x + i : x);
				int atZ = edge(across ? z : z + i);
				if (!isStart(atX, half)) {
					ground.wall(atX, atZ, atX, atZ);
				}
			}
		}
		for (int woods = whole(random, 0, 2); woods > 0; woods--) {
			int x = whole(random, 0, SIZE - 8);
			int z = whole(random, 0, SIZE - 8);
			ground.forest(x, z, edge(x + whole(random, 4, 14)), edge(z + whole(random, 4, 14)));
		}
		return ground;
	}

	private static void hill(ArenaGround ground, int half, int fromX, int fromZ, int toX, int toZ, int height) {
		for (int x = fromX; x <= edge(toX); x++) {
			if (!isStart(x, half) && fromZ <= edge(toZ)) {
				ground.height(x, fromZ, x, edge(toZ), height);
			}
		}
	}

	private static CombatValues combat(double damage, int interval, double reach, double armour, boolean shield) {
		return new CombatValues(20, damage, interval, reach, "", armour, 0, 0, 0, 0, shield);
	}

	public static ArenaSetup likeTheGame(boolean archers, long seed) {
		SplittableRandom random = new SplittableRandom(seed);
		return setup(random, new ArenaGround(SIZE, SIZE), 12, 10, archers ? 0 : 10, GAME_SWORD, GAME_BOW, GAME_AMMUNITION,
			GAME_SPEED);
	}

	public static ArenaSetup archersAgainstSwords(int swords, int size, long seed) {
		SplittableRandom random = new SplittableRandom(seed);
		ArenaSetup equal = setup(random, new ArenaGround(SIZE, SIZE), 12, 10, new int[] {0, 10}, GAME_SWORD, GAME_BOW,
			GAME_AMMUNITION, GAME_SPEED);
		double moved = (size - SIZE) / 2.0;
		return new ArenaSetup(new ArenaGround(size, size), moved(equal.red(), moved),
			moved(equal.blue().subList(0, swords), moved), equal.mostTicks());
	}

	private static List<Start> moved(List<Start> starts, double by) {
		return starts.stream().map(start -> new Start(start.x() + by, start.z() + by, start.combat(), start.ranged(),
			start.ammunition(), start.speed())).toList();
	}

	private static ArenaSetup setup(SplittableRandom random, ArenaGround ground, int half, int each, int close,
			CombatValues sword, CombatValues bow, int ammunition, double speed) {
		return setup(random, ground, half, each, new int[] {close, close}, sword, bow, ammunition, speed);
	}

	private static ArenaSetup setup(SplittableRandom random, ArenaGround ground, int half, int each, int[] closeOfSides,
			CombatValues sword, CombatValues bow, int ammunition, double speed) {
		List<List<Start>> sides = List.of(new ArrayList<>(), new ArrayList<>());
		for (int side = 0; side < sides.size(); side++) {
			int way = side == 0 ? -1 : 1;
			int close = closeOfSides[side];
			for (int i = 0; i < each; i++) {
				boolean shoots = i >= close;
				int place = shoots ? i - close : i;
				double depth = place / RANK * SPACING + LOOSE * random.nextDouble() + (shoots && close > 0 ? RANK_DEPTH : 0);
				double x = SIZE / 2.0 + way * (half + depth);
				double z = SIZE / 2.0 + (place % RANK - (RANK - 1) / 2.0) * SPACING + LOOSE * (random.nextDouble() - 0.5);
				sides.get(side).add(new Start(x, z, shoots ? bow : sword, shoots, shoots ? ammunition : 0, speed));
			}
		}
		return new ArenaSetup(ground, sides.get(0), sides.get(1), LONGEST);
	}

	public static ArenaSetup equal(long seed) {
		SplittableRandom random = new SplittableRandom(seed);
		int half = whole(random, 5, 18);
		ArenaGround ground = ground(random, half);
		int each = whole(random, 4, 12);
		double mix = random.nextDouble();
		int close = mix < 0.3 ? each : mix < 0.6 ? 0 : whole(random, 1, each - 1);
		CombatValues sword = combat(random.nextDouble(4, 8), whole(random, 12, 30), random.nextDouble(2.5, 4),
			random.nextDouble(0, 15), random.nextDouble() < 0.6);
		CombatValues bow = combat(random.nextDouble(4, 8), whole(random, 30, 80), random.nextDouble(12, 40),
			random.nextDouble(0, 8), false);
		int ammunition = whole(random, 8, 40);
		double speed = random.nextDouble(0.2, 0.28);
		if (random.nextBoolean()) {
			return setup(random, ground, half, each, close, GAME_SWORD, GAME_BOW, GAME_AMMUNITION, GAME_SPEED);
		}
		return setup(random, ground, half, each, close, sword, bow, ammunition, speed);
	}
}
