package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public final class VehicleLine {
	public static final double GAP = 4;

	public record Slot(UnitType unit, double across) {
	}

	private VehicleLine() {
	}

	public static List<Slot> arrange(Collection<UnitType> units) {
		List<UnitType> vehicles = units.stream().filter(UnitType::isCraft)
			.sorted(Comparator.comparing(UnitType::domain)
				.thenComparingDouble((UnitType unit) -> unit.body().length()).thenComparing(UnitType::id))
			.toList();
		double edge = -width(vehicles) / 2;
		List<Slot> slots = new ArrayList<>();
		for (UnitType unit : vehicles) {
			slots.add(new Slot(unit, edge + unit.body().width() / 2));
			edge += unit.body().width() + GAP;
		}
		return slots;
	}

	private static double width(List<UnitType> vehicles) {
		return vehicles.stream().mapToDouble(unit -> unit.body().width()).sum() + GAP * Math.max(0, vehicles.size() - 1);
	}
}
