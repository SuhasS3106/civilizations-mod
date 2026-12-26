package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import java.util.IntSummaryStatistics;
import java.util.function.Predicate;
import java.util.stream.IntStream;

public sealed interface GateOpening {
	String TOO_LARGE = "civilizations.gate.too_large";
	String NOT_CLOSED = "civilizations.gate.not_closed";

	record Found(Pos corner, int width, int height) implements GateOpening {
	}

	record Refused(String reasonKey) implements GateOpening {
	}

	static GateOpening find(Predicate<Pos> isFree, Pos start, boolean alongX) {
		if (!isFree.test(start)) {
			return new Refused(NOT_CLOSED);
		}
		int left = free(isFree, start, alongX, -1, 0);
		int right = free(isFree, start, alongX, 1, 0);
		int down = free(isFree, start, alongX, 0, -1);
		int up = free(isFree, start, alongX, 0, 1);
		int width = left + right + 1;
		int height = down + up + 1;
		if (width > Gate.LARGEST_SIDE || height > Gate.LARGEST_SIDE) {
			return new Refused(TOO_LARGE);
		}
		Pos corner = cell(start, alongX, -left, -down);
		return isAClosedRectangle(isFree, corner, alongX, width, height)
			? new Found(corner, width, height) : new Refused(NOT_CLOSED);
	}

	static GateOpening inGatehouse(PlacedTemplate gatehouse, int floor, boolean alongX) {
		IntSummaryStatistics x = gatehouse.footprint().stream().mapToInt(Pos::x).summaryStatistics();
		IntSummaryStatistics z = gatehouse.footprint().stream().mapToInt(Pos::z).summaryStatistics();
		Pos middle = new Pos((x.getMin() + x.getMax()) / 2, floor + 1, (z.getMin() + z.getMax()) / 2);
		return find(pos -> pos.y() > floor && !gatehouse.blocks().containsKey(pos), middle, alongX);
	}

	private static boolean isAClosedRectangle(Predicate<Pos> isFree, Pos corner, boolean alongX, int width, int height) {
		boolean isWhole = IntStream.range(0, width * height)
			.allMatch(i -> isFree.test(cell(corner, alongX, i % width, i / width)));
		boolean sidesAreClosed = IntStream.range(0, height).noneMatch(y ->
			isFree.test(cell(corner, alongX, -1, y)) || isFree.test(cell(corner, alongX, width, y)));
		boolean endsAreClosed = IntStream.range(0, width).noneMatch(x ->
			isFree.test(cell(corner, alongX, x, -1)) || isFree.test(cell(corner, alongX, x, height)));
		return isWhole && sidesAreClosed && endsAreClosed;
	}

	private static int free(Predicate<Pos> isFree, Pos start, boolean alongX, int across, int up) {
		int steps = 0;
		while (steps < Gate.LARGEST_SIDE && isFree.test(cell(start, alongX, across * (steps + 1), up * (steps + 1)))) {
			steps++;
		}
		return steps;
	}

	private static Pos cell(Pos from, boolean alongX, int across, int up) {
		return from.offset(alongX ? across : 0, up, alongX ? 0 : across);
	}
}
