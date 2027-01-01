package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Telegraph {
	public static final String OFFICE = "civilizations:telegraph_office";
	public static final int POLE_SPACING = 16;

	public record Line(int fromVillageId, int toVillageId, boolean cut) {
	}

	public enum Wire {
		NONE,
		WORKING,
		CUT
	}

	private Telegraph() {
	}

	public static boolean hasAnOffice(CivWorldState state, int villageId) {
		return Villages.byId(state, villageId).stream().flatMap(village -> village.buildings.stream())
			.anyMatch(building -> building.definitionId().equals(OFFICE));
	}

	public static Wire wire(CivWorldState state, Link link) {
		boolean line = link.state != LinkState.NO_ROUTE
			&& Kingdoms.of(state, link.fromVillageId).filter(kingdom -> isALine(state, kingdom, link)).isPresent();
		if (!line) {
			return Wire.NONE;
		}
		return link.state == LinkState.WORKING ? Wire.WORKING : Wire.CUT;
	}

	public static List<Line> lines(CivWorldState state, Kingdom kingdom) {
		return state.links.stream()
			.filter(link -> link.state != LinkState.NO_ROUTE && isALine(state, kingdom, link))
			.map(link -> new Line(link.fromVillageId, link.toVillageId, link.state != LinkState.WORKING))
			.distinct()
			.toList();
	}

	public static List<Pos> polePositions(CivWorldState state, Line line) {
		Optional<Village> from = Villages.byId(state, line.fromVillageId());
		Optional<Village> to = Villages.byId(state, line.toVillageId());
		if (from.isEmpty() || to.isEmpty()) {
			return List.of();
		}
		Pos a = from.get().centre;
		Pos b = to.get().centre;
		double distance = Math.hypot(b.x() - a.x(), b.z() - a.z());
		int steps = Math.max(1, (int) Math.floor(distance / POLE_SPACING));
		List<Pos> poles = new ArrayList<>(steps);
		for (int i = 1; i < steps; i++) {
			double t = (double) i / steps;
			int x = (int) Math.round(a.x() + (b.x() - a.x()) * t);
			int y = (int) Math.round(a.y() + (b.y() - a.y()) * t);
			int z = (int) Math.round(a.z() + (b.z() - a.z()) * t);
			poles.add(new Pos(x, y, z));
		}
		return poles;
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
