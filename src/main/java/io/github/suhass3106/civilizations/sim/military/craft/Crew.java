package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class Crew {
	public static final String DRIVER = "driver";
	public static final String GUNNER = "gunner";
	public static final double BOARDING_DISTANCE = 8;
	private static final List<String> FIRST_SEATS = List.of(DRIVER, GUNNER);

	private Crew() {
	}

	public static List<String> seats(UnitType type) {
		return type.crew().seats().stream().sorted(Comparator.comparingInt(Crew::rank)).toList();
	}

	private static int rank(String seat) {
		int place = FIRST_SEATS.indexOf(seat);
		return place < 0 ? FIRST_SEATS.size() : place;
	}

	public static Optional<Craft> craft(CivWorldState state, int craftId) {
		return state.military.crafts.stream().filter(craft -> craft.id == craftId).findFirst();
	}

	public static Optional<Craft> craftOf(CivWorldState state, SoldierId id) {
		return state.military.crafts.stream().filter(craft -> craft.crew.containsValue(id)).findFirst();
	}

	public static Optional<SoldierId> driver(Craft craft, UnitType type) {
		return seats(type).stream().filter(craft.crew::containsKey).findFirst().map(craft.crew::get);
	}

	public static Optional<String> board(CivWorldState state, MilitaryCatalog catalog, int craftId, SoldierId id) {
		Optional<Craft> craft = craft(state, craftId).filter(c -> c.care.isReady());
		Optional<Squad> squad = Armies.squadOf(state, id);
		if (craft.isEmpty() || squad.isEmpty() || !mayBoard(state, craft.get(), squad.get(), id)) {
			return Optional.empty();
		}
		Optional<String> seat = catalog.unit(craft.get().typeId).stream()
			.flatMap(type -> seats(type).stream())
			.filter(free -> !craft.get().crew.containsKey(free) && !craft.get().playerSeats.contains(free))
			.findFirst();
		seat.ifPresent(free -> {
			craft.get().crew.put(free, id);
			craft.get().capture = null;
			link(state, craft.get(), squad.get());
		});
		return seat;
	}

	private static boolean mayBoard(CivWorldState state, Craft craft, Squad squad, SoldierId id) {
		return !craft.isAPost()
			&& Armies.ofSquad(state, squad.id).filter(army -> army.kingdomId == craft.kingdomId).isPresent()
			&& squad.member(id).filter(soldier -> soldier.state == SoldierState.READY).isPresent()
			&& craftOf(state, id).isEmpty()
			&& (craft.crew.isEmpty() || squad.crafts.contains(craft.id));
	}

	private static void link(CivWorldState state, Craft craft, Squad squad) {
		if (!squad.crafts.contains(craft.id)) {
			unlink(state, craft);
			squad.crafts.add(craft.id);
		}
	}

	static void unlink(CivWorldState state, Craft craft) {
		Armies.squads(state).forEach(squad -> squad.crafts.remove(Integer.valueOf(craft.id)));
	}

	public static boolean leave(CivWorldState state, MilitaryCatalog catalog, SoldierId id) {
		Optional<Craft> craft = craftOf(state, id);
		craft.ifPresent(c -> {
			c.crew.values().remove(id);
			catalog.unit(c.typeId).ifPresent(type -> moveUp(c, type));
			if (c.crew.isEmpty()) {
				CraftParts.stop(c);
			}
		});
		return craft.isPresent();
	}

	static void leaveAll(Craft craft) {
		craft.crew.clear();
		CraftParts.stop(craft);
	}

	static void moveUp(Craft craft, UnitType type) {
		moveUp(craft, type, craft.playerSeats);
	}

	public static void moveUp(Craft craft, UnitType type, Set<String> takenByPlayers) {
		List<String> seats = seats(type);
		List<String> open = seats.stream().filter(seat -> !takenByPlayers.contains(seat)).toList();
		List<SoldierId> crew = open.stream().filter(craft.crew::containsKey).map(craft.crew::get).toList();
		if (open.isEmpty() || crew.size() < craft.crew.size() || crew.isEmpty() || craft.crew.containsKey(open.getFirst())) {
			return;
		}
		craft.crew.clear();
		for (int i = 0; i < crew.size(); i++) {
			craft.crew.put(open.get(i), crew.get(i));
		}
	}

	static void fill(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type) {
		int taken = craft.crew.size() + craft.playerSeats.size();
		if (!craft.care.isReady() || !CraftParts.canMove(craft) || taken >= type.crew().seats().size()) {
			return;
		}
		for (Army army : state.military.armies) {
			if (army.kingdomId == craft.kingdomId) {
				army.squads.stream().filter(squad -> squad.unitId.equals(craft.typeId)).forEach(squad ->
					squad.members.stream().filter(soldier -> isNear(craft, soldier, BOARDING_DISTANCE)).map(soldier -> soldier.id)
						.forEach(id -> board(state, catalog, craft.id, id)));
			}
		}
	}

	static boolean isNear(Craft craft, Soldier soldier, double distance) {
		return craft.motion.position().subtract(soldier.position).horizontalLength() <= distance;
	}
}
