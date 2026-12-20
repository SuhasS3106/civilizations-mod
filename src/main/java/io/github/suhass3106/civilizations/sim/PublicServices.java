package io.github.suhass3106.civilizations.sim;

import java.util.ArrayList;
import java.util.List;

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
