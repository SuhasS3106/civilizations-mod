package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class Groups {
	static final String ALL = "all";
	static final String CLOSE = "close";
	static final String RANGED = "ranged";
	static final String ARTILLERY = "artillery";
	static final String VEHICLES = "vehicles";
	static final String SHIPS = "ships";
	static final String AIRCRAFT = "aircraft";
	private static final String LEADS = "leads";
	static final String MAIN = "main";
	static final String SIDE = "side";
	static final String FIRST_HALF = "first_half";
	static final String SECOND_HALF = "second_half";
	private static final int SIDE_PART = 3;

	private Groups() {
	}

	static Map<Integer, String> divide(List<Squad> squads, Set<String> wanted, MilitaryCatalog catalog) {
		Map<Integer, String> groups = new LinkedHashMap<>();
		List<Squad> close = new ArrayList<>();
		for (Squad squad : squads) {
			if (wanted.contains(VEHICLES) && leads(catalog, squad)) {
				groups.put(squad.id, VEHICLES);
			} else if (wanted.contains(SHIPS) && sails(catalog, squad)) {
				groups.put(squad.id, SHIPS);
			} else if (Artillery.is(catalog, squad)) {
				groups.put(squad.id, ARTILLERY);
			} else if (wanted.contains(RANGED) && shoots(catalog, squad)) {
				groups.put(squad.id, RANGED);
			} else {
				close.add(squad);
			}
		}
		int side = close.size() < 2 ? 0 : Math.ceilDiv(close.size(), SIDE_PART);
		for (int i = 0; i < close.size(); i++) {
			String group = ALL;
			if (wanted.contains(SIDE)) {
				group = i >= close.size() - side ? SIDE : MAIN;
			} else if (wanted.contains(FIRST_HALF)) {
				group = i % 2 == 0 ? FIRST_HALF : SECOND_HALF;
			} else if (wanted.contains(CLOSE)) {
				group = CLOSE;
			}
			groups.put(close.get(i).id, group);
		}
		return groups;
	}

	private static boolean sails(MilitaryCatalog catalog, Squad squad) {
		return catalog.unit(squad.unitId).filter(type -> type.domain() == UnitType.Domain.SEA).isPresent();
	}

	private static boolean leads(MilitaryCatalog catalog, Squad squad) {
		return catalog.unit(squad.unitId).filter(type -> type.ai().parameters().getOrDefault(LEADS, 0.0) > 0).isPresent();
	}

	static boolean shoots(MilitaryCatalog catalog, Squad squad) {
		return catalog.combat(squad.unitId).shoots();
	}
}
