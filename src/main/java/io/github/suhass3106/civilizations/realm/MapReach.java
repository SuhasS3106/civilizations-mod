package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.ExploredChunks;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.ui.view.ViewPart.Rect;

final class MapReach {
	static final int MARGIN = 512;

	private static final String SITE_PREFIX = "s:";
	private static final int CHUNK = 16;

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

	static Rect of(CivWorldState state, Village viewed, ExploredChunks explored) {
		MapReach reach = new MapReach(viewed);
		Kingdoms.of(state, viewed.id).ifPresent(kingdom ->
			kingdom.villageIds.forEach(id -> Villages.byId(state, id).ifPresent(reach::include)));
		explored.districts().stream().filter(key -> key.startsWith(SITE_PREFIX)).map(SiteKey::parse)
			.forEach(reach::include);
		explored.bounds().ifPresent(reach::include);
		return new Rect(reach.minX - MARGIN, reach.minZ - MARGIN, reach.maxX + MARGIN, reach.maxZ + MARGIN);
	}

	private void include(Village village) {
		include(village.centre.x(), village.centre.z());
	}

	private void include(SiteKey site) {
		include(site.cellX() * SettlementSites.CELL + SettlementSites.CELL / 2,
			site.cellZ() * SettlementSites.CELL + SettlementSites.CELL / 2);
	}

	private void include(ExploredChunks.Bounds bounds) {
		include(bounds.minChunkX() * CHUNK, bounds.minChunkZ() * CHUNK);
		include((bounds.maxChunkX() + 1) * CHUNK, (bounds.maxChunkZ() + 1) * CHUNK);
	}

	private void include(int x, int z) {
		minX = Math.min(minX, x);
		maxX = Math.max(maxX, x);
		minZ = Math.min(minZ, z);
		maxZ = Math.max(maxZ, z);
	}
}
