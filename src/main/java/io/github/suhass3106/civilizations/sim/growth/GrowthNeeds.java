package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Optional;

public final class GrowthNeeds {
	private GrowthNeeds() {
	}

	public static boolean allowed(Village v, SimConfig c) {
		return v.status == Village.Status.RULED
			&& v.autoGrowth
			&& v.buildings.stream().anyMatch(b -> Building.TOWN_HALL.equals(b.definitionId()) && !b.legacy())
			&& (v.growthJobId == null || v.constructionQueue.stream().noneMatch(j -> j.id == v.growthJobId))
			&& v.approval.value() >= c.strikeThreshold();
	}

	public static Optional<Need> need(Village v, SimConfig c) {
		if (!allowed(v, c)) {
			return Optional.empty();
		}
		long consumption = DailyStep.foodConsumption(v, c);
		if (DailyStep.foodProduction(v, c) <= consumption && v.food < c.growthFoodBufferDays() * consumption) {
			return Optional.of(Need.FOOD);
		}
		if (DailyStep.freeBeds(v) < c.growthFreeBeds()) {
			return Optional.of(Need.BEDS);
		}
		long capacity = v.stockpile.capacity();
		if (capacity > 0 && v.stockpile.total() >= c.growthStorageFraction() * capacity) {
			return Optional.of(Need.STORAGE);
		}
		return Optional.empty();
	}
}
