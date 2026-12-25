package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class Voyages {
	public static final String CARRIES = "carries";
	public static final String NO_SHIP = "no_ship";
	public static final String NO_SAILORS = "no_sailors";
	public static final String SHIPS_TOO_SMALL = "ships_too_small";
	public static final String NO_SEA_ROUTE = "no_sea_route";
	public static final double SHIP_IS_NEAR = 512;
	public static final int ROOM_OF_A_CRAFT = 8;
	private static final double FLEET = 64;

	public sealed interface Result {
	}

	public record Ready(List<Integer> ships, Vec3d place, int depth) implements Result {
		public Ready {
			ships = List.copyOf(ships);
		}
	}

	public record Refused(String reasonKey) implements Result {
	}

	private Voyages() {
	}

	public static boolean isShip(UnitType type) {
		return CraftKind.of(type.movement().kind()) == CraftKind.HULL;
	}

	public static Result prepare(CivWorldState state, MilitaryCatalog catalog, Army army) {
		Optional<Vec3d> middle = Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
		List<Craft> near = middle.map(place -> shipsNear(state, catalog, army, place)).orElse(List.of());
		if (near.isEmpty()) {
			return new Refused(NO_SHIP);
		}
		Map<String, Long> sailors = new HashMap<>();
		List<Craft> manned = new ArrayList<>();
		double room = 0;
		long load = load(state, catalog, army);
		for (Craft ship : near) {
			UnitType type = catalog.unit(ship.typeId).orElseThrow();
			long free = sailors.computeIfAbsent(ship.typeId, id -> sailors(army, id));
			boolean sailsAlong = manned.isEmpty() || distance(ship, manned.getFirst().motion.position()) <= FLEET;
			if (room < load && sailsAlong && free >= type.crew().minimum()) {
				sailors.put(ship.typeId, free - Math.min(free, type.crew().seats().size()));
				manned.add(ship);
				room += type.ai().parameters().getOrDefault(CARRIES, 0.0);
			}
		}
		if (manned.isEmpty()) {
			return new Refused(NO_SAILORS);
		}
		return room < load ? new Refused(SHIPS_TOO_SMALL)
			: new Ready(manned.stream().map(ship -> ship.id).toList(), manned.getFirst().motion.position(),
				depth(manned, catalog));
	}

	public static int depth(List<Craft> ships, MilitaryCatalog catalog) {
		return ships.stream().flatMap(ship -> catalog.unit(ship.typeId).stream())
			.mapToInt(type -> (int) Math.ceil(type.movement().waterDepth())).max().orElse(1);
	}

	public static boolean board(CivWorldState state, MilitaryCatalog catalog, Army army, List<Integer> ships) {
		for (int id : ships) {
			Optional<Craft> ship = Crew.craft(state, id);
			if (ship.isEmpty()) {
				return false;
			}
			army.squads.stream().filter(squad -> squad.unitId.equals(ship.get().typeId))
				.flatMap(squad -> List.copyOf(squad.members).stream())
				.forEach(soldier -> Crew.board(state, catalog, id, soldier.id));
			if (!isManned(catalog, ship.get()) || !belongsTo(army, ship.get())) {
				return false;
			}
		}
		return true;
	}

	public static List<Craft> ships(CivWorldState state, MilitaryCatalog catalog, Army army) {
		return state.military.crafts.stream()
			.filter(craft -> !craft.crew.isEmpty() && belongsTo(army, craft)
				&& catalog.unit(craft.typeId).filter(Voyages::isShip).isPresent())
			.toList();
	}

	private static boolean isManned(MilitaryCatalog catalog, Craft ship) {
		return catalog.unit(ship.typeId).filter(type -> ship.crew.size() >= type.crew().minimum()).isPresent();
	}

	private static boolean belongsTo(Army army, Craft craft) {
		return army.squads.stream().anyMatch(squad -> squad.crafts.contains(craft.id));
	}

	private static List<Craft> shipsNear(CivWorldState state, MilitaryCatalog catalog, Army army, Vec3d place) {
		return state.military.crafts.stream()
			.filter(craft -> craft.kingdomId == army.kingdomId && craft.care.isReady() && CraftParts.canMove(craft)
				&& !craft.steered)
			.filter(craft -> catalog.unit(craft.typeId).filter(Voyages::isShip).isPresent())
			.filter(craft -> craft.crew.isEmpty() || belongsTo(army, craft))
			.filter(craft -> distance(craft, place) <= SHIP_IS_NEAR)
			.sorted(Comparator.comparingDouble((Craft craft) -> distance(craft, place)).thenComparingInt(craft -> craft.id))
			.toList();
	}

	private static double distance(Craft craft, Vec3d place) {
		return craft.motion.position().subtract(place).horizontalLength();
	}

	private static long sailors(Army army, String unitId) {
		return army.squads.stream().filter(squad -> squad.unitId.equals(unitId))
			.flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state == SoldierState.READY).count();
	}

	private static long load(CivWorldState state, MilitaryCatalog catalog, Army army) {
		long soldiers = army.squads.stream().mapToLong(squad -> squad.members.size()).sum();
		long crafts = state.military.crafts.stream()
			.filter(craft -> !craft.crew.isEmpty() && belongsTo(army, craft)
				&& catalog.unit(craft.typeId).filter(type -> !isShip(type)).isPresent())
			.count();
		return soldiers + crafts * ROOM_OF_A_CRAFT;
	}

	public static int shipOf(List<Craft> ships, Squad squad, Soldier soldier) {
		for (int i = 0; i < ships.size(); i++) {
			if (ships.get(i).crew.containsValue(soldier.id)) {
				return i;
			}
		}
		return ships.isEmpty() ? 0 : Math.floorMod(squad.id, ships.size());
	}
}
