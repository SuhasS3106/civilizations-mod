package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.OrderTarget;

public enum TargetKind {
	PLACE,
	AREA,
	SQUAD,
	CRAFT,
	SETTLEMENT,
	STRUCTURE,
	ROUTE,
	PLAYER;

	public static TargetKind of(OrderTarget target) {
		return switch (target) {
			case OrderTarget.Place place -> PLACE;
			case OrderTarget.Area area -> AREA;
			case OrderTarget.SquadTarget squad -> SQUAD;
			case OrderTarget.CraftTarget craft -> CRAFT;
			case OrderTarget.Settlement settlement -> SETTLEMENT;
			case OrderTarget.Structure structure -> STRUCTURE;
			case OrderTarget.Route route -> ROUTE;
			case OrderTarget.PlayerTarget player -> PLAYER;
		};
	}
}
