package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute;
import io.github.suhass3106.civilizations.sim.military.craft.SeaRoute.Cell;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class SeaLookout {
	public static final String BLOCKED = "sea_route_blocked";

	@FunctionalInterface
	public interface Search {
		void around(March march, int depth, Set<Cell> blocked, Consumer<Optional<March>> then);
	}

	private final Map<Integer, Set<Cell>> seen = new HashMap<>();

	public void look(CivWorldState state, MilitaryCatalog catalog, Predicate<Pos> isSolid, Search search) {
		seen.keySet().removeIf(id -> Armies.byId(state, id).filter(Army::isAboard).isEmpty());
		for (Army army : state.military.armies) {
			if (army.isAboard()) {
				look(army, Voyages.depth(Voyages.ships(state, catalog, army), catalog), isSolid, search);
			}
		}
	}

	private void look(Army army, int depth, Predicate<Pos> isSolid, Search search) {
		March march = army.march;
		List<Pos> route = SeaMarch.places(march.shipRoute());
		Set<Cell> harbours = route.isEmpty() ? Set.of()
			: new HashSet<>(List.of(Cell.of(route.getFirst()), Cell.of(route.getLast())));
		Optional<Cell> wall = SeaRoute.firstBlocked(route,
			place -> !harbours.contains(Cell.of(place)) && isSolid.test(place));
		army.waitsAtSea = wall.isPresent();
		if (wall.isEmpty() || !seen.computeIfAbsent(army.id, id -> new HashSet<>()).add(wall.get())) {
			return;
		}
		search.around(march, depth, Set.copyOf(seen.get(army.id)), found -> found
			.filter(around -> army.march == march)
			.ifPresent(around -> {
				army.march = around;
				army.waitsAtSea = false;
			}));
	}
}
