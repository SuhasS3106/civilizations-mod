package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.ui.view.ViewPart.Rect;
import java.util.Set;

final class MapReach {
	static final int MARGIN = 1024;

	private static final String SITE_PREFIX = "s:";

	private int minX;
	private int minZ;
	private int maxX;
	private int maxZ;

	private MapReach(Village viewed) {
		minX = viewed.centre.x();
		maxX = viewed.centre.x();
		minZ = viewed.centre.z();
		maxZ = viewed.centre.z();
	}

	static Rect of(CivWorldState state, Village viewed, Set<Integer> knownKingdoms, Set<String> knownDistricts) {
		MapReach reach = new MapReach(viewed);
		for (Kingdom kingdom : state.kingdoms) {
			if (knownKingdoms.contains(kingdom.id)) {
				kingdom.villageIds.forEach(id -> Villages.byId(state, id).ifPresent(reach::include));
			}
		}
		knownDistricts.stream().filter(key -> key.startsWith(SITE_PREFIX)).map(SiteKey::parse).forEach(reach::include);
		return new Rect(reach.minX - MARGIN, reach.minZ - MARGIN, reach.maxX + MARGIN, reach.maxZ + MARGIN);
	}

	private void include(Village village) {
		include(village.centre.x(), village.centre.z());
	}

	private void include(SiteKey site) {
		include(site.cellX() * SettlementSites.CELL + SettlementSites.CELL / 2,
			site.cellZ() * SettlementSites.CELL + SettlementSites.CELL / 2);
	}

	private void include(int x, int z) {
		minX = Math.min(minX, x);
		maxX = Math.max(maxX, x);
		minZ = Math.min(minZ, z);
		maxZ = Math.max(maxZ, z);
	}
}
