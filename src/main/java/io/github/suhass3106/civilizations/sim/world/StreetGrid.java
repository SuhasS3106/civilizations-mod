package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

final class StreetGrid {
	static final int MAIN_HALF = 2;
	static final int MIN_SIDE_LENGTH = 24;

	private static final int SIDE_HALF = 1;
	private static final int MIN_SPACING = 22;
	private static final int MAX_SPACING = 34;

	enum Kind {
		MAIN,
		SIDE,
		ACCESS,
		PARK_PATH
	}

	record Line(Kind kind, CardinalDir out, int from, int to, int sideFrom, int sideTo) {
		Area area() {
			return Area.frame(out, from, to, sideFrom, sideTo);
		}

		Area beside(boolean right, int start, int width, int depth) {
			return right
				? Area.frame(out, start, start + width - 1, sideTo + 1, sideTo + depth)
				: Area.frame(out, start, start + width - 1, sideFrom - depth, sideFrom - 1);
		}

		CardinalDir towardsStreet(boolean right) {
			return out.rotate(right ? 3 : 1);
		}

		Line endingAt(int end) {
			return new Line(kind, out, from, end, sideFrom, sideTo);
		}
	}

	private StreetGrid() {
	}

	static List<Line> mainStreets(int squareHalf, int half) {
		List<Line> lines = new ArrayList<>();
		for (CardinalDir out : CardinalDir.values()) {
			lines.add(new Line(Kind.MAIN, out, squareHalf + 1, half, -MAIN_HALF, MAIN_HALF));
		}
		return lines;
	}

	static List<Line> sideStreets(int inner, Area townHall, SplittableRandom random) {
		List<Line> lines = new ArrayList<>();
		CardinalDir spine = random.nextBoolean() ? CardinalDir.NORTH : CardinalDir.EAST;
		for (CardinalDir along : List.of(spine, spine.opposite())) {
			for (CardinalDir out : List.of(along.rotate(1), along.rotate(3))) {
				int distance = spacing(random);
				while (distance + SIDE_HALF <= inner) {
					Line line = sideStreet(along, out, distance, inner, random);
					if (line.area().grown(1).intersects(townHall)) {
						distance++;
						continue;
					}
					lines.add(line);
					distance += spacing(random);
				}
			}
		}
		return lines;
	}

	private static Line sideStreet(CardinalDir along, CardinalDir out, int distance, int inner, SplittableRandom random) {
		int from = MAIN_HALF + 1;
		int longest = inner - from + 1;
		int length = Math.min(longest, random.nextInt(MIN_SIDE_LENGTH, Math.max(MIN_SIDE_LENGTH, longest) + 1));
		int centre = out.rotate(1) == along ? distance : -distance;
		return new Line(Kind.SIDE, out, from, from + length - 1, centre - SIDE_HALF, centre + SIDE_HALF);
	}

	private static int spacing(SplittableRandom random) {
		return random.nextInt(MIN_SPACING, MAX_SPACING + 1);
	}
}
