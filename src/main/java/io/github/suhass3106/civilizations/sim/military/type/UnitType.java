package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.craft.Weight;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record UnitType(String id, String family, String era, Domain domain, Travel movement, Crew crew, double health,
		Map<String, String> equipment, Map<String, Part> parts, List<String> weapons, Supply supply, Cost cost,
		SquadRule squad, Mind ai, Body body, double countsAs) {
	public UnitType {
		equipment = Map.copyOf(equipment);
		parts = Map.copyOf(parts);
		weapons = List.copyOf(weapons);
	}

	public enum Domain {
		LAND,
		AIR,
		SEA
	}

	public record Travel(String kind, double speed, double turnRadius, double slope, double waterDepth,
			double minimumSpeed, double acceleration, double boostSpeed, double agility, Optional<Mount> mount,
			Weight weight) {
	}

	public record Mount(double health, double footSpeed) {
	}

	public record Crew(List<String> seats, int minimum) {
		public static final Crew NONE = new Crew(List.of(), 0);

		public Crew {
			seats = List.copyOf(seats);
		}
	}

	public record Part(double health, double armourThreshold, double armour, Map<String, Double> sides) {
		public Part {
			sides = Map.copyOf(sides);
		}

		public double thresholdOn(String side) {
			return sides.getOrDefault(side, armourThreshold);
		}
	}

	public record Upkeep(Map<String, Integer> goods, int crowns) {
		public static final Upkeep NONE = new Upkeep(Map.of(), 0);

		public Upkeep {
			goods = Map.copyOf(goods);
		}
	}

	public record Supply(double foodPerDay, double ammunitionPerDay, double fuelPerBlock, String fuel, double tank) {
		public static final Supply NONE = new Supply(0, 0, 0, "", 0);

		public boolean usesFuel() {
			return fuelPerBlock > 0 && tank > 0 && !fuel.isEmpty();
		}
	}

	public record Cost(Map<String, Integer> goods, int labour, String madeIn, Upkeep upkeep) {
		public Cost {
			goods = Map.copyOf(goods);
		}
	}

	public record SquadRule(int minimum, int maximum, List<String> orderSet) {
		public SquadRule {
			orderSet = List.copyOf(orderSet);
		}
	}

	public record Mind(String behaviour, Map<String, Double> parameters, Set<HelpRequest.Target> answers) {
		public Mind {
			parameters = Map.copyOf(parameters);
			answers = Set.copyOf(answers);
		}
	}

	public record Helm(double ahead, double right, double height) {
	}

	public record Body(String kind, String model, double width, double height, String icon, double length,
			double seatHeight, Optional<Helm> helm, boolean turret, Optional<FlightDeck> deck) {
		public Body {
			length = length > 0 ? length : width;
			deck = deck == null ? Optional.empty() : deck;
		}

		public Body(String kind, String model, double width, double height, String icon, double length,
				double seatHeight, Optional<Helm> helm, boolean turret) {
			this(kind, model, width, height, icon, length, seatHeight, helm, turret, Optional.empty());
		}
	}

	public double sightFactor() {
		return ai.parameters().getOrDefault("sight", 1.0);
	}

	public boolean spotsForGuns() {
		return ai.parameters().getOrDefault("artillery_spotter", 0.0) > 0;
	}

	public double npcShare() {
		return ai.parameters().getOrDefault("npc_share", 1.0);
	}

	public double distance() {
		return ai.parameters().getOrDefault("distance", 0.0);
	}

	public double decoys() {
		return ai.parameters().getOrDefault("decoys", 0.0);
	}

	public boolean isCraft() {
		return !parts.isEmpty();
	}
}
