package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RailForms {
	public enum LineProblem {
		SAME_VILLAGE,
		ALREADY_LINKED,
		TOO_FAR
	}

	private static final long TICKS_PER_HOUR = 1000;

	private RailForms() {
	}

	public static List<CarKind> train(int wagons, int coaches) {
		List<CarKind> cars = new ArrayList<>();
		cars.add(CarKind.LOCOMOTIVE);
		for (int i = 0; i < wagons; i++) {
			cars.add(CarKind.WAGON);
		}
		for (int i = 0; i < coaches; i++) {
			cars.add(CarKind.COACH);
		}
		return cars;
	}

	public static double length(List<CarKind> cars) {
		return cars.stream().mapToDouble(CarKind::length).sum();
	}

	public static boolean fits(ViewPart.LineRow line, List<CarKind> cars) {
		return length(cars) <= line.longestTrain();
	}

	public static boolean lineFull(ViewPart.LineRow line) {
		return line.trains().size() >= line.maxTrains();
	}

	public static int distance(ViewPart.StationRow a, ViewPart.StationRow b) {
		return (int) Math.round(Math.hypot(a.x() - b.x(), a.z() - b.z()));
	}

	public record QuotePart(String key, long crowns) {
	}

	public static List<QuotePart> quoteParts(LineQuote quote) {
		List<QuotePart> parts = new ArrayList<>();
		addPart(parts, "track", quote.track());
		addPart(parts, "earthwork", quote.earthwork());
		addPart(parts, "bridges", quote.bridges());
		addPart(parts, "cantilevers", quote.cantilevers());
		return parts;
	}

	private static void addPart(List<QuotePart> parts, String name, long crowns) {
		if (crowns != 0) {
			parts.add(new QuotePart("civilizations.rail.part." + name, crowns));
		}
	}

	public static long hoursLeft(long ticks) {
		return (ticks + TICKS_PER_HOUR - 1) / TICKS_PER_HOUR;
	}

	public static Optional<LineProblem> problem(ViewPart.LinesPart part, ViewPart.StationRow from,
			ViewPart.StationRow to) {
		if (from.villageId() == to.villageId()) {
			return Optional.of(LineProblem.SAME_VILLAGE);
		}
		boolean linked = part.lines().stream()
			.filter(l -> l.status() != EdgeStatus.FAILED)
			.anyMatch(l -> l.fromVillageId() == from.villageId() && l.toVillageId() == to.villageId()
				|| l.fromVillageId() == to.villageId() && l.toVillageId() == from.villageId());
		if (linked) {
			return Optional.of(LineProblem.ALREADY_LINKED);
		}
		if (distance(from, to) > part.terms().maxRouteLength()) {
			return Optional.of(LineProblem.TOO_FAR);
		}
		return Optional.empty();
	}
}
