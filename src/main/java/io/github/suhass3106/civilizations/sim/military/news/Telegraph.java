package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Telegraph {
	public static final String OFFICE = "civilizations:telegraph_office";

	public record Line(int fromVillageId, int toVillageId, boolean cut) {
	}

	private Telegraph() {
	}

	public static boolean hasAnOffice(CivWorldState state, int villageId) {
		return Villages.byId(state, villageId).stream().flatMap(village -> village.buildings.stream())
			.anyMatch(building -> building.definitionId().equals(OFFICE));
	}

	public static List<Line> lines(CivWorldState state, Kingdom kingdom) {
		return state.links.stream()
			.filter(link -> link.state != LinkState.NO_ROUTE && isALine(state, kingdom, link))
			.map(link -> new Line(link.fromVillageId, link.toVillageId, link.state != LinkState.WORKING))
			.toList();
	}

	private static boolean isALine(CivWorldState state, Kingdom kingdom, Link link) {
		return kingdom.villageIds.contains(link.fromVillageId) && kingdom.villageIds.contains(link.toVillageId)
			&& hasAnOffice(state, link.fromVillageId) && hasAnOffice(state, link.toVillageId);
	}

	public static boolean connected(CivWorldState state, int from, int to) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, from);
		if (kingdom.isEmpty() || !hasAnOffice(state, from)) {
			return false;
		}
		List<Line> lines = lines(state, kingdom.get()).stream().filter(line -> !line.cut()).toList();
		Set<Integer> reached = new HashSet<>(Set.of(from));
		Deque<Integer> open = new ArrayDeque<>(reached);
		while (!open.isEmpty() && !reached.contains(to)) {
			int village = open.poll();
			lines.stream()
				.filter(line -> line.fromVillageId() == village || line.toVillageId() == village)
				.map(line -> line.fromVillageId() == village ? line.toVillageId() : line.fromVillageId())
				.filter(reached::add).forEach(open::add);
		}
		return reached.contains(to);
	}

	static boolean carries(CivWorldState state, Optional<Village> from, Optional<Village> to) {
		return from.isPresent() && to.isPresent() && connected(state, from.get().id, to.get().id);
	}
}
