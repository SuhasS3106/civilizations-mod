package io.github.suhass3106.civilizations.sim.military.portal;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

public final class PortalLinks {
	public static final String MESSENGERS = "portal_messengers";
	public static final String ARMIES = "portal_armies";
	public static final int PARTS_PER_BUILDER = 4;
	private static final String ONLY_BUILDINGS = "building";

	private PortalLinks() {
	}

	public static Optional<PortalLink> byId(CivWorldState state, int id) {
		return state.military.portalLinks.stream().filter(link -> link.id == id).findFirst();
	}

	public static Optional<Pos> portal(CivWorldState state, Village village) {
		if (!PlaytestSwitch.NPC_PORTALS.value(state).equals(ONLY_BUILDINGS)) {
			return Optional.ofNullable(state.military.ruinedPortals.get(village.id));
		}
		return village.buildings.stream()
			.filter(building -> building.definitionId().equals(Building.PORTAL_BUILDING))
			.map(Building::origin)
			.findFirst();
	}

	public static void daily(CivWorldState state, Optional<RoadSize> size) {
		if (size.isEmpty()) {
			retireAll(state, state.military.portalLinks);
			state.military.portalLinks.clear();
			return;
		}
		state.military.ruinedPortals.keySet().removeIf(id -> Villages.byId(state, id).isEmpty());
		List<PortalLink> removed = state.military.portalLinks.stream()
			.filter(link -> !link.size.equals(size.get()) || !isValid(state, link)).toList();
		retireAll(state, removed);
		state.military.portalLinks.removeAll(removed);
		state.kingdoms.stream().filter(kingdom -> Research.has(state, kingdom, MESSENGERS))
			.forEach(kingdom -> plan(state, kingdom, size.get()));
		state.military.portalLinks.forEach(link -> build(state, link));
	}

	private static void retireAll(CivWorldState state, List<PortalLink> removed) {
		removed.stream().filter(link -> !link.laid.isEmpty()).forEach(state.military.retiredPortalLinks::add);
	}

	private static boolean isValid(CivWorldState state, PortalLink link) {
		return hasPortal(state, link, link.firstVillageId, link.firstPortal)
			&& hasPortal(state, link, link.secondVillageId, link.secondPortal);
	}

	private static boolean hasPortal(CivWorldState state, PortalLink link, int villageId, Pos place) {
		return Kingdoms.of(state, villageId).filter(kingdom -> kingdom.id == link.kingdomId).isPresent()
			&& Villages.byId(state, villageId).flatMap(village -> portal(state, village)).filter(place::equals).isPresent();
	}

	private static void plan(CivWorldState state, Kingdom kingdom, RoadSize size) {
		List<Village> towns = state.villages.stream()
			.filter(village -> kingdom.villageIds.contains(village.id) && portal(state, village).isPresent())
			.sorted((a, b) -> a.id == kingdom.capitalId ? -1 : b.id == kingdom.capitalId ? 1 : a.id - b.id)
			.toList();
		for (Village town : towns) {
			Village centre = towns.getFirst();
			if (town != centre && !isLinked(state, centre.id, town.id)) {
				state.military.portalLinks.add(new PortalLink(state.military.newId(), kingdom.id, centre.id, town.id,
					portal(state, centre).orElseThrow(), portal(state, town).orElseThrow(), size));
			}
		}
	}

	private static boolean isLinked(CivWorldState state, int one, int other) {
		return state.military.portalLinks.stream().anyMatch(link ->
			link.firstVillageId == one && link.secondVillageId == other
				|| link.firstVillageId == other && link.secondVillageId == one);
	}

	private static void build(CivWorldState state, PortalLink link) {
		int parts = (builders(state, link.firstVillageId) + builders(state, link.secondVillageId)) * PARTS_PER_BUILDER;
		Iterator<Integer> broken = link.broken.iterator();
		while (parts > 0 && broken.hasNext()) {
			link.laid.remove(broken.next());
			broken.remove();
			parts--;
		}
		link.finishedParts = Math.min(link.road().parts().size(), link.finishedParts + parts);
	}

	private static int builders(CivWorldState state, int villageId) {
		return Villages.byId(state, villageId)
			.map(village -> (int) village.citizens.stream().filter(Citizen::townBuilder).count()).orElse(0);
	}
}
