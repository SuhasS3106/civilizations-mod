package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;

final class StreetGrid {
	static final int MAIN_HALF = 2;
	static final int MIN_SIDE_LENGTH = 16;

	private static final int VILLAGE_MAIN_HALF = 1;
	private static final int CAPITAL_MAIN_HALF = 2;
	private static final int SIDE_HALF = 1;
	private static final int MIN_SPACING = 21;
	private static final int MAX_SPACING = 29;
	private static final int MIN_PARALLEL_GAP = 16;
	private static final int BLOCK_CLEARANCE = 9;

	enum Kind {
		MAIN,
		SIDE,
		ACCESS,
		PARK_PATH
	}

	record Line(Kind kind, CardinalDir out, int from, int to, int sideFrom, int sideTo, int parent) {
		Line(Kind kind, CardinalDir out, int from, int to, int sideFrom, int sideTo) {
			this(kind, out, from, to, sideFrom, sideTo, -1);
		}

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
			return new Line(kind, out, from, end, sideFrom, sideTo, parent);
		}
	}

	private record Arm(int mainIndex, CardinalDir along, CardinalDir out) {
	}

	private StreetGrid() {
	}

	static int mainHalf(boolean capital) {
		return capital ? CAPITAL_MAIN_HALF : VILLAGE_MAIN_HALF;
	}

	static List<Line> mainStreets(int squareHalf, int half, int mainHalf) {
		List<Line> lines = new ArrayList<>();
		for (CardinalDir out : CardinalDir.values()) {
			lines.add(new Line(Kind.MAIN, out, squareHalf + 1, half, -mainHalf, mainHalf));
		}
		return lines;
	}

	static List<Line> sideStreets(int inner, int mainHalf, int squareHalf, Area townHall, Area square,
			List<Line> existing, SplittableRandom random) {
		List<Line> added = new ArrayList<>();
		int baseIndex = existing.size();
		List<Arm> arms = new ArrayList<>();
		for (int i = 0; i < existing.size(); i++) {
			Line main = existing.get(i);
			if (main.kind() != Kind.MAIN) {
				continue;
			}
			CardinalDir along = main.out();
			arms.add(new Arm(i, along, along.rotate(1)));
			arms.add(new Arm(i, along, along.rotate(3)));
		}
		Collections.shuffle(arms, new Random(random.nextLong()));
		for (Arm arm : arms) {
			int distance = squareHalf + random.nextInt(12, 18);
			while (distance + SIDE_HALF <= inner - 5) {
				Line candidate = sideStreet(arm.along(), arm.out(), arm.mainIndex(), distance, inner, mainHalf, random);
				if (candidate == null) {
					break;
				}
				if (candidate.area().grown(1).intersects(townHall)) {
					distance++;
					continue;
				}
				Line fitted = fitCandidate(candidate, townHall, square, added);
				if (fitted != null) {
					int index = baseIndex + added.size();
					added.add(fitted);
					maybeAddSpur(fitted, index, inner, townHall, square, added, random);
				}
				distance += spacing(random);
			}
		}
		return added;
	}

	private static Line sideStreet(CardinalDir along, CardinalDir out, int parent, int distance, int inner,
			int mainHalf, SplittableRandom random) {
		int from = mainHalf + 1;
		int longest = inner - from + 1;
		if (longest < MIN_SIDE_LENGTH) {
			return null;
		}
		int length = Math.min(longest, random.nextInt(MIN_SIDE_LENGTH, Math.max(MIN_SIDE_LENGTH, longest) + 1));
		int centre = out.rotate(1) == along ? distance : -distance;
		return new Line(Kind.SIDE, out, from, from + length - 1, centre - SIDE_HALF, centre + SIDE_HALF, parent);
	}

	private static Line fitCandidate(Line candidate, Area townHall, Area square, List<Line> added) {
		if (candidate.area().grown(1).intersects(square) || candidate.area().grown(1).intersects(townHall)) {
			return null;
		}
		Line current = candidate;
		for (Line other : added) {
			if (other.out() == current.out() || other.out() == current.out().opposite()) {
				if (parallelConflict(current, other)) {
					return null;
				}
				continue;
			}
			Area area = current.area();
			Area otherArea = other.area();
			if (otherArea.to(current.out()) < current.from() || !area.grown(BLOCK_CLEARANCE).intersects(otherArea)) {
				continue;
			}
			int stopAt = otherArea.from(current.out()) - 1;
			if (stopAt >= current.from() + MIN_SIDE_LENGTH - 1
					&& otherArea.grown(1).intersects(current.endingAt(stopAt).area())) {
				current = current.endingAt(stopAt);
			} else if (stopAt - BLOCK_CLEARANCE >= current.from() + MIN_SIDE_LENGTH - 1) {
				current = current.endingAt(stopAt - BLOCK_CLEARANCE);
			} else if (otherArea.from(current.out()) <= current.to() + BLOCK_CLEARANCE) {
				return null;
			}
		}
		if (current.area().grown(1).intersects(square) || current.area().grown(1).intersects(townHall)) {
			return null;
		}
		return current;
	}

	private static boolean parallelConflict(Line a, Line b) {
		Area aArea = a.area();
		Area bArea = b.area();
		if (a.out().dx() != 0) {
			return aArea.minZ() - MIN_PARALLEL_GAP <= bArea.maxZ() && bArea.minZ() - MIN_PARALLEL_GAP <= aArea.maxZ()
				&& aArea.minX() - 4 <= bArea.maxX() && bArea.minX() - 4 <= aArea.maxX();
		}
		return aArea.minX() - MIN_PARALLEL_GAP <= bArea.maxX() && bArea.minX() - MIN_PARALLEL_GAP <= aArea.maxX()
			&& aArea.minZ() - 4 <= bArea.maxZ() && bArea.minZ() - 4 <= aArea.maxZ();
	}

	private static void maybeAddSpur(Line parent, int parentIndex, int inner, Area townHall, Area square,
			List<Line> added, SplittableRandom random) {
		int span = parent.to() - parent.from() + 1;
		if (span < 24 || random.nextInt(10) >= 5) {
			return;
		}
		int anchor = parent.from() + span / 2 + random.nextInt(-3, 4);
		boolean positiveSide = parent.sideFrom() > 0;
		CardinalDir spurOut = positiveSide ? parent.out().rotate(1) : parent.out().rotate(3);
		int edge = positiveSide ? parent.sideTo() : -parent.sideFrom();
		int maxTo = inner - 2;
		if (edge + 12 > maxTo) {
			return;
		}
		int end = Math.min(maxTo, edge + random.nextInt(12, Math.max(13, maxTo - edge + 1)));
		int centre = spurOut.rotate(1) == parent.out() ? anchor : -anchor;
		Line spur = new Line(Kind.SIDE, spurOut, edge + 1, end, centre - SIDE_HALF, centre + SIDE_HALF, parentIndex);
		if (spur.to() - spur.from() + 1 < 10) {
			return;
		}
		Line fitted = fitCandidate(spur, townHall, square, added);
		if (fitted != null && fitted.to() - fitted.from() + 1 >= 10) {
			added.add(fitted);
		}
	}

	private static int spacing(SplittableRandom random) {
		return random.nextInt(MIN_SPACING, MAX_SPACING + 1);
	}
}
