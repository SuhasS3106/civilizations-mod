package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Removal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class Removals {
	private static final String DEMANDS = "demands_removal";
	private static final String LOST_LAND = "base_on_our_land";

	private Removals() {
	}

	public static void demand(CivWorldState state, Kingdom loser, Kingdom builder, Village complex, long lastDay,
			int days) {
		if (loser.playerRuled()) {
			Members.tell(state, loser, state.lastTick, LOST_LAND, List.of(builder.name));
			return;
		}
		state.military.records.removals.add(new Removal(loser.id, builder.id, complex.id, lastDay));
		Members.tell(state, builder, state.lastTick, DEMANDS, List.of(loser.name, complex.name, Integer.toString(days)));
	}

	public static Optional<Removal> between(CivWorldState state, int from, int to) {
		return all(state, from, to).findFirst();
	}

	static boolean isWaiting(CivWorldState state, int from, int to, long day) {
		return all(state, from, to).anyMatch(removal -> day < removal.lastDay());
	}

	private static Stream<Removal> all(CivWorldState state, int from, int to) {
		return state.military.records.removals.stream().filter(removal -> removal.from() == from && removal.to() == to);
	}

	public static void refuse(CivWorldState state, Removal removal, long day) {
		state.military.records.removals.replaceAll(other -> other.equals(removal)
			? new Removal(removal.from(), removal.to(), removal.villageId(), Math.min(day, removal.lastDay())) : other);
	}

	public static void dropSettled(CivWorldState state) {
		List<Removal> settled = state.military.records.removals.stream().filter(removal -> isSettled(state, removal))
			.toList();
		state.military.records.removals.removeAll(settled);
		settled.stream().filter(removal -> between(state, removal.from(), removal.to()).isEmpty())
			.forEach(removal -> Kingdoms.byId(state, removal.from())
				.ifPresent(loser -> Relations.forgive(loser, removal.to(), Relations.BASE)));
	}

	private static boolean isSettled(CivWorldState state, Removal removal) {
		return Peace.gone(state, removal.from()) || Villages.byId(state, removal.villageId())
			.flatMap(complex -> Kingdoms.of(state, complex.id)).filter(owner -> owner.id == removal.to()).isEmpty();
	}
}
