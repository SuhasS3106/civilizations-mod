package io.github.suhass3106.civilizations.sim.world;

import java.util.List;
import java.util.Optional;

public record SettlementQuery(boolean capital, String biome) {
	private static final String VILLAGE_PREFIX = "village_";
	private static final String CAPITAL_PREFIX = "capital_";
	private static final String MINECRAFT_PREFIX = "minecraft:";

	public static Optional<SettlementQuery> parse(String path) {
		if (path.equals("village")) {
			return Optional.of(new SettlementQuery(false, null));
		}
		if (path.equals("capital")) {
			return Optional.of(new SettlementQuery(true, null));
		}
		if (path.startsWith(VILLAGE_PREFIX) && path.length() > VILLAGE_PREFIX.length()) {
			return Optional.of(new SettlementQuery(false, MINECRAFT_PREFIX + path.substring(VILLAGE_PREFIX.length())));
		}
		if (path.startsWith(CAPITAL_PREFIX) && path.length() > CAPITAL_PREFIX.length()) {
			return Optional.of(new SettlementQuery(true, MINECRAFT_PREFIX + path.substring(CAPITAL_PREFIX.length())));
		}
		return Optional.empty();
	}

	public boolean matches(SettlementSite site) {
		return site.capital() == capital && (biome == null || site.biome().equals(biome));
	}

	public static Optional<SettlementSite> findNearest(SettlementSites sites, int x, int z, int maxCells,
			List<SettlementQuery> queries) {
		if (queries.isEmpty()) {
			return Optional.empty();
		}
		return sites.nearest(x, z, maxCells, site -> queries.stream().anyMatch(query -> query.matches(site)));
	}
}
