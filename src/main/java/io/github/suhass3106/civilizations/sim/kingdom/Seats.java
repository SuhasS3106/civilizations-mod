package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record Seats(Map<String, Realm> founded, Map<String, Realm> cells, List<Seat> planted,
		Map<String, Realm> claims) {
	public record Seat(String key, GroundPad pad, Realm realm) {
		public ReachSite place() {
			return new ReachSite(key, pad);
		}
	}

	public static Seats of(CivWorldState state) {
		Map<String, Realm> founded = new HashMap<>();
		Map<String, Realm> cells = new HashMap<>();
		List<Seat> planted = new ArrayList<>();
		Map<String, Realm> claims = new HashMap<>();
		state.kingdoms.stream()
			.filter(kingdom -> kingdom.siteCell != null)
			.forEach(kingdom -> cells.putIfAbsent(kingdom.siteCell, Realm.of(kingdom.id)));
		state.villages.stream().sorted(Comparator.comparingInt(village -> village.id)).forEach(village ->
			Kingdoms.of(state, village.id).ifPresent(kingdom -> village.landKey().ifPresent(key -> {
				if (DistrictKey.isPlanted(key)) {
					planted.add(new Seat(key, padOf(village), Realm.of(kingdom.id)));
				} else {
					founded.putIfAbsent(key, Realm.of(kingdom.id));
				}
			})));
		state.claimedLands.forEach((key, id) ->
			Kingdoms.byId(state, id).ifPresent(kingdom -> claims.put(key, Realm.of(kingdom.id))));
		return new Seats(Map.copyOf(founded), Map.copyOf(cells), List.copyOf(planted), Map.copyOf(claims));
	}

	public Realm realmOf(SettlementSite site) {
		return realmOf(site.key().text());
	}

	public Realm realmOf(String seatKey) {
		if (DistrictKey.isPlanted(seatKey)) {
			return planted.stream().filter(seat -> seat.key().equals(seatKey)).map(Seat::realm).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("not a planted seat: " + seatKey));
		}
		if (DistrictKey.isResource(seatKey)) {
			return claims.get(seatKey);
		}
		Realm owner = founded.get(seatKey);
		if (owner != null) {
			return owner;
		}
		String cell = Founding.cellText(SiteKey.parse(seatKey));
		return cells.getOrDefault(cell, Realm.ofCell(cell));
	}

	private static GroundPad padOf(Village village) {
		int half = SettlementPlanner.HALF_VILLAGE;
		return new GroundPad(village.centre.x(), village.centre.z(), half, half, village.centre.y());
	}
}
