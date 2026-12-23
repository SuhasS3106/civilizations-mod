package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import java.util.List;

public final class OutpostLinks {
	private OutpostLinks() {
	}

	public static void refresh(CivWorldState state) {
		for (Village village : state.villages) {
			if (village.parentId != null && Claims.holdsItsLand(state, village)) {
				Villages.byId(state, village.parentId).ifPresent(parent -> connect(state, village, parent));
			}
		}
		state.links.removeIf(link -> Villages.byId(state, link.fromVillageId).isEmpty()
			|| Villages.byId(state, link.toVillageId).isEmpty());
	}

	private static void connect(CivWorldState state, Village outpost, Village parent) {
		List<Link> roads = state.links.stream()
			.filter(link -> link.kind == LinkKind.ROAD && link.fromVillageId == outpost.id)
			.toList();
		if (roads.stream().anyMatch(link -> link.toVillageId == parent.id)) {
			return;
		}
		Link opened = new Link(outpost.id, parent.id, LinkKind.ROAD, LinkState.WORKING,
			(int) Math.round(outpost.centre.horizontalDistance(parent.centre)));
		roads.forEach(old -> opened.shipments.addAll(old.shipments));
		state.links.removeAll(roads);
		state.links.add(opened);
	}
}
