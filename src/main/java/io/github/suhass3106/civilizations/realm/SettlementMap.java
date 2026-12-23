package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.realm.WorldForecast.PlannedSettlement;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomNames;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.Outlines;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

final class SettlementMap {
	static final int REFRESH_TICKS = 100;

	private static final int NO_KINGDOM_COLOUR = 0xA6ACAF;

	private record Inputs(MapWindow window, int villageId, int planned, int villages, ViewPart.Rect reach,
			ViewPart.SightPart sight) {
	}

	private Inputs inputs;
	private long madeAt;
	private ViewPart.SettlementsPart part;

	ViewPart.SettlementsPart update(CivWorldState state, List<PlannedSettlement> planned, MapWindow window,
			Village viewed, ViewPart.Rect reach, ViewPart.SightPart sight, long now) {
		Inputs next = new Inputs(window, viewed.id, planned.size(), state.villages.size(), reach, sight);
		if (!next.equals(inputs) || now - madeAt >= REFRESH_TICKS) {
			inputs = next;
			madeAt = now;
			part = new ViewPart.SettlementsPart(shapes(state, planned, sight, viewed), reach);
		}
		return part;
	}

	static List<ViewPart.SettlementShape> shapes(CivWorldState state, List<PlannedSettlement> planned,
			ViewPart.SightPart sight, Village viewed) {
		Map<String, PlannedSettlement> bySite = new HashMap<>();
		planned.forEach(settlement -> bySite.put(settlement.site().key().text(), settlement));
		Set<String> founded = new HashSet<>();
		List<ViewPart.SettlementShape> shapes = new ArrayList<>();
		for (Village village : state.villages) {
			if (village.siteKey != null) {
				founded.add(village.siteKey);
			}
			if (sight.seesBlock(village.centre.x(), village.centre.z())) {
				shapes.add(seenPart(living(state, village, Optional.ofNullable(bySite.get(village.siteKey)),
					village.id == viewed.id), sight));
			}
		}
		for (PlannedSettlement settlement : planned) {
			SettlementSite site = settlement.site();
			if (!founded.contains(site.key().text()) && sight.seesBlock(site.x(), site.z())) {
				shapes.add(seenPart(future(state, settlement), sight));
			}
		}
		return List.copyOf(shapes);
	}

	private static ViewPart.SettlementShape seenPart(ViewPart.SettlementShape shape, ViewPart.SightPart sight) {
		List<ViewPart.Outline> buildings = shape.buildings().stream()
			.filter(building -> sight.seesBlock((building.minX() + building.maxX()) / 2,
				(building.minZ() + building.maxZ()) / 2)).toList();
		return new ViewPart.SettlementShape(shape.name(), shape.kingdom(), shape.colour(), shape.capital(), shape.x(),
			shape.z(), shape.streets(), buildings);
	}

	private static ViewPart.SettlementShape living(CivWorldState state, Village village,
			Optional<PlannedSettlement> planned, boolean viewed) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
		List<ViewPart.Outline> buildings = viewed ? List.of() : Stream.concat(
			village.buildings.stream().map(building -> Outlines.of(building, false)),
			village.constructionQueue.stream().map(job -> Outlines.of(job.target, true))).toList();
		return new ViewPart.SettlementShape(village.name, kingdom.map(k -> k.name).orElse(""),
			kingdom.map(k -> k.colour).orElse(NO_KINGDOM_COLOUR), kingdom.filter(k -> k.capitalId == village.id).isPresent(),
			village.centre.x(), village.centre.z(), planned.map(PlannedSettlement::streets).orElse(List.of()), buildings);
	}

	private static ViewPart.SettlementShape future(CivWorldState state, PlannedSettlement settlement) {
		SettlementSite site = settlement.site();
		Optional<Kingdom> kingdom = Founding.founded(state, site.key());
		return new ViewPart.SettlementShape(KingdomNames.settlement(site.seed()),
			kingdom.map(k -> k.name).orElseGet(() -> KingdomNames.kingdom(state, settlement.capitalSeed())),
			kingdom.map(k -> k.colour).orElseGet(() -> KingdomNames.colour(site.key().cellX(), site.key().cellZ())),
			site.capital(), site.x(), site.z(), settlement.streets(), settlement.buildings());
	}
}
