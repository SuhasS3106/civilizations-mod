package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.Reach.ReachSite;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record Seats(Map<String, Realm> founded, Map<String, Realm> cells, List<Seat> planted,
		Map<String, Realm> claims) {
	public record Seat(String key, GroundPad pad, Realm realm) {
		public static Seat planned(CivWorldState state, Pos place, Optional<Integer> kingdomId) {
			return planned(Kingdoms.freeVillageId(state), place,
				Realm.of(kingdomId.orElseGet(() -> Kingdoms.freeKingdomId(state))));
		}

		static Seat planned(int villageId, Pos place, Realm realm) {
			return new Seat(DistrictKey.planted(villageId), padAt(place), realm);
		}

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
					planted.add(new Seat(key, padAt(village.centre), Realm.of(kingdom.id)));
				} else {
					founded.putIfAbsent(key, Realm.of(kingdom.id));
				}
			})));
		state.claimedLands.forEach((key, id) ->
			Kingdoms.byId(state, id).ifPresent(kingdom -> claims.put(key, Realm.of(kingdom.id))));
		return new Seats(Map.copyOf(founded), Map.copyOf(cells), List.copyOf(planted), Map.copyOf(claims));
	}

	Set<String> changedKeys(Seats later, WorldPlanView plan) {
		Set<String> changed = new HashSet<>();
		Stream.of(this, later).flatMap(seats -> seats.planted.stream())
			.filter(seat -> !planted.contains(seat) || !later.planted.contains(seat))
			.map(Seat::key)
			.forEach(changed::add);
		Stream.of(this, later).flatMap(seats -> seats.claims.keySet().stream())
			.filter(key -> !Objects.equals(claims.get(key), later.claims.get(key)))
			.forEach(changed::add);
		Stream<String> inCells = Stream.of(this, later).flatMap(seats -> seats.cells.keySet().stream())
			.filter(cell -> !Objects.equals(cells.get(cell), later.cells.get(cell)))
			.flatMap(cell -> sitesOf(cell, plan));
		Stream.concat(inCells, Stream.of(this, later).flatMap(seats -> seats.founded.keySet().stream()))
			.filter(key -> !realmOf(key).equals(later.realmOf(key)))
			.forEach(changed::add);
		return changed;
	}

	Set<String> keysOfKingdoms(WorldPlanView plan) {
		return Stream.of(founded.keySet().stream(), planted.stream().map(Seat::key), claims.keySet().stream(),
				cells.keySet().stream().flatMap(cell -> sitesOf(cell, plan)))
			.flatMap(keys -> keys)
			.collect(Collectors.toSet());
	}

	private static Stream<String> sitesOf(String cell, WorldPlanView plan) {
		SiteKey capital = Founding.capitalKey(cell);
		return plan.sites().inCell(capital.cellX(), capital.cellZ()).stream().map(site -> site.key().text());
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

	Seats with(Seat seat) {
		return new Seats(founded, cells, Stream.concat(planted.stream(), Stream.of(seat)).toList(), claims);
	}

	boolean hasPlanted(String seatKey) {
		return planted.stream().anyMatch(seat -> seat.key().equals(seatKey));
	}

	private static GroundPad padAt(Pos centre) {
		int half = SettlementPlanner.HALF_VILLAGE;
		return new GroundPad(centre.x(), centre.z(), half, half, centre.y());
	}
}
