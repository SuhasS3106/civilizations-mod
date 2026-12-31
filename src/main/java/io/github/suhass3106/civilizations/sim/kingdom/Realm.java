package io.github.suhass3106.civilizations.sim.kingdom;

public record Realm(Integer kingdomId, String siteCell) {
	public static Realm of(int kingdomId) {
		return new Realm(kingdomId, null);
	}

	public static Realm ofCell(String siteCell) {
		return new Realm(null, siteCell);
	}

	public String key() {
		return kingdomId != null ? "k:" + kingdomId : "c:" + siteCell;
	}
}
