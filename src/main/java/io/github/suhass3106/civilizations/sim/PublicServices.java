package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

public final class PublicServices {
	public static final int STOREHOUSE_CITIZENS = 20;
	public static final int TOWN_HALL_2_CITIZENS = 40;
	public static final int WAREHOUSE_CITIZENS = 70;
	public static final int TOWN_HALL_3_CITIZENS = 100;
	public static final long RAIL_DAYS = 20;
	public static final String TRAIN_STATION = "civilizations:train_station";

	public enum Service {
		FOOD_FIELDS,
		STOREHOUSE,
		TOWN_HALL_2,
		WAREHOUSE,
		TRAIN_STATION,
		TOWN_HALL_3,
		RAIL_LINE
	}

	private PublicServices() {
	}

	public static List<Service> expected(Village village, boolean playerRuled, long daysSinceCrown) {
		List<Service> list = new ArrayList<>();
		if (village.kind != VillageKind.SETTLEMENT) {
			return list;
		}
		long citizens = living(village);
		list.add(Service.FOOD_FIELDS);
		if (citizens >= STOREHOUSE_CITIZENS) {
			list.add(Service.STOREHOUSE);
		}
		if (citizens >= TOWN_HALL_2_CITIZENS) {
			list.add(Service.TOWN_HALL_2);
		}
		if (citizens >= WAREHOUSE_CITIZENS) {
			list.add(Service.WAREHOUSE);
			list.add(Service.TRAIN_STATION);
		}
		if (citizens >= TOWN_HALL_3_CITIZENS) {
			list.add(Service.TOWN_HALL_3);
			if (playerRuled && daysSinceCrown >= RAIL_DAYS) {
				list.add(Service.RAIL_LINE);
			}
		}
		return list;
	}

	public static List<Service> missing(Village village, SimConfig config, boolean playerRuled, long daysSinceCrown,
			boolean railToAnother) {
		return expected(village, playerRuled, daysSinceCrown).stream()
			.filter(s -> !provided(village, config, s, railToAnother))
			.toList();
	}

	public static boolean connectedByRail(CivWorldState state, Village village) {
		return state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.MAIN && e.status == EdgeStatus.ACTIVE)
			.anyMatch(e -> joinsAnother(state, e, village.id));
	}

	private static boolean joinsAnother(CivWorldState state, RailEdge edge, int villageId) {
		OptionalInt from = villageOf(state, edge.fromNode);
		OptionalInt to = villageOf(state, edge.toNode);
		return from.isPresent() && to.isPresent() && (from.getAsInt() == villageId) != (to.getAsInt() == villageId);
	}

	private static OptionalInt villageOf(CivWorldState state, int nodeId) {
		return state.rail.node(nodeId).map(n -> OptionalInt.of(n.villageId())).orElse(OptionalInt.empty());
	}

	public static double score(List<Service> expected, List<Service> missing) {
		if (expected.isEmpty()) {
			return 1.0;
		}
		return 1.0 - (double) missing.size() / expected.size();
	}

	private static boolean provided(Village village, SimConfig config, Service service, boolean railToAnother) {
		return switch (service) {
			case FOOD_FIELDS -> DailyStep.foodProduction(village, config) >= DailyStep.foodConsumption(village, config);
			case STOREHOUSE -> hasBuilding(village, Building.STOREHOUSE, 1);
			case TOWN_HALL_2 -> hasBuilding(village, Building.TOWN_HALL, 2);
			case WAREHOUSE -> hasBuilding(village, Building.WAREHOUSE, 1);
			case TRAIN_STATION -> hasBuilding(village, TRAIN_STATION, 1);
			case TOWN_HALL_3 -> hasBuilding(village, Building.TOWN_HALL, 3);
			case RAIL_LINE -> railToAnother;
		};
	}

	private static boolean hasBuilding(Village village, String definitionId, int minLevel) {
		return village.buildings.stream()
			.anyMatch(b -> b.definitionId().equals(definitionId) && b.level() >= minLevel);
	}

	private static long living(Village village) {
		return village.citizens.stream().filter(c -> !c.dead).count();
	}
}
