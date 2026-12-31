package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Seats.Seat;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public record LandTaken(String seatKey, int chunks, Map<Realm, Integer> lost) {
	public static LandTaken of(String seatKey, LandChange change) {
		Seats seatsBefore = change.before().seats();
		Realm taker = change.after().seats().realmOf(seatKey);
		List<Optional<Realm>> ownersBefore = change.now().entrySet().stream()
			.flatMap(tile -> tile.getValue().seatByChunk().entrySet().stream()
				.filter(chunk -> chunk.getValue().equals(seatKey))
				.map(chunk -> change.old().get(tile.getKey()).seatByChunk().get(chunk.getKey())))
			.map(seat -> Optional.ofNullable(seat).map(seatsBefore::realmOf))
			.filter(owner -> !owner.equals(Optional.of(taker)))
			.toList();
		Map<Realm, Integer> lost = ownersBefore.stream()
			.flatMap(Optional::stream)
			.collect(Collectors.groupingBy(Function.identity(), Collectors.summingInt(chunk -> 1)));
		return new LandTaken(seatKey, ownersBefore.size(), lost);
	}

	public static LandTaken planned(Territory land, Seat seat) {
		return of(seat.key(), LandChange.of(land, land.seats().with(seat)));
	}

	public Map<Integer, Integer> lostByKingdom() {
		Map<Integer, Integer> byKingdom = new TreeMap<>();
		lost.forEach((realm, count) -> {
			if (realm.kingdomId() != null) {
				byKingdom.put(realm.kingdomId(), count);
			}
		});
		return byKingdom;
	}

	public static List<LandTaken> settle(CivWorldState state, LandChange change, long day) {
		List<LandTaken> taken = new ArrayList<>();
		for (int i = 0; i < state.flags.size(); i++) {
			FlagSite flag = state.flags.get(i);
			Optional<String> seat = Villages.byId(state, flag.villageId())
				.flatMap(Village::landKey)
				.filter(change.after().seats()::hasPlanted);
			if (flag.settled() || seat.isEmpty()) {
				continue;
			}
			state.flags.set(i, flag.settle());
			if (!change.before().seats().hasPlanted(seat.get())) {
				LandTaken land = of(seat.get(), change);
				land.punish(state, change.after().seats().realmOf(seat.get()).kingdomId(), flag.planter(), day);
				taken.add(land);
			}
		}
		return taken;
	}

	private void punish(CivWorldState state, int takerId, Optional<PlayerRef> planter, long day) {
		lostByKingdom().keySet().forEach(id -> Kingdoms.byId(state, id).ifPresent(loser -> {
			Relations.event(loser, takerId, Relations.LAND_TAKEN, Relations.LAND_TAKEN_POINTS);
			planter.ifPresent(player -> Reputation.apply(loser, player, Reputation.LAND_TAKEN_POINTS, day));
		}));
	}
}
