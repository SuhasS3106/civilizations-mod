package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.rail.BridgeOffer;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.plan.PassingPlaces;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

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

	public static List<Integer> withStop(List<Integer> stops, int villageId) {
		return Stream.concat(stops.stream(), Stream.of(villageId)).toList();
	}

	public static List<Integer> withoutStop(List<Integer> stops, int index) {
		List<Integer> left = new ArrayList<>(stops);
		left.remove(index);
		return List.copyOf(left);
	}

	public static List<Integer> earlier(List<Integer> stops, int index) {
		List<Integer> moved = new ArrayList<>(stops);
		Collections.swap(moved, index, Math.max(0, index - 1));
		return List.copyOf(moved);
	}

	public static double length(List<CarKind> cars) {
		return cars.stream().mapToDouble(CarKind::length).sum();
	}

	public static boolean fits(ViewPart.LineRow line, List<CarKind> cars) {
		return length(cars) <= line.longestTrain();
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

	public static Optional<String> quoteNote(ViewPart.LineRow line, LineQuote quote) {
		if (line.isABranch()) {
			return Optional.of("civilizations.rail.note.branch");
		}
		if (quote.bridge() != BridgeOffer.AS_WIDE_AS_THE_TRACKS) {
			return Optional.of(quote.bridge() == BridgeOffer.OLD_BRIDGE ? "civilizations.rail.note.keeps_bridge"
				: "civilizations.rail.note.wider_bridge");
		}
		if (quote.tracks() > 1 || PassingPlaces.wanted(line.length()) == 0) {
			return Optional.empty();
		}
		return Optional.of(quote.placesToPass() > 0 ? "civilizations.rail.note.places_to_pass"
			: "civilizations.rail.note.no_place_to_pass");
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
