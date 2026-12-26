package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.HoverMovement;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.Supply;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

public final class AirDrop {
	public static final String JUMPS = "jumps";
	public static final String SOLDIERS = "soldiers";
	public static final String BUSY = "drop_busy";
	public static final String NOT_PARATROOPERS = "not_paratroopers";
	public static final String OVER_AN_ALLY = "over_an_ally";
	public static final String NO_DRY_PLACE = "no_dry_place";
	public static final String NO_PLANE = "no_plane";
	public static final double RADIUS = 48;
	static final double MEETING = 16;
	private static final int SPACE = 4;
	private static final double AT_THE_AIRFIELD = 192;
	private static final double LATE = 12;
	private static final long LONGEST_FALL = 1200;
	private static final double FED = 96;

	public interface Ground {
		OptionalDouble dry(double x, double z);
	}

	private AirDrop() {
	}

	public static List<Vec3d> places(Ground ground, Vec3d target, int soldiers) {
		int steps = (int) (RADIUS / SPACE);
		List<Vec3d> around = new ArrayList<>();
		for (int x = -steps; x <= steps; x++) {
			for (int z = -steps; z <= steps; z++) {
				around.add(new Vec3d(x * SPACE, 0, z * SPACE));
			}
		}
		around.removeIf(offset -> offset.horizontalLength() > RADIUS);
		around.sort(Comparator.comparingDouble(Vec3d::horizontalLength));
		List<Vec3d> places = new ArrayList<>();
		for (Vec3d offset : around) {
			if (places.size() == soldiers) {
				break;
			}
			double x = Math.floor(target.x() + offset.x()) + 0.5;
			double z = Math.floor(target.z() + offset.z()) + 0.5;
			ground.dry(x, z).ifPresent(y -> places.add(new Vec3d(x, y, z)));
		}
		return places;
	}

	public static Optional<String> order(CivWorldState state, MilitaryCatalog catalog, Army army, Vec3d target,
			Ground ground, long tick) {
		Optional<String> refusal = refusal(state, catalog, army, target);
		if (refusal.isPresent()) {
			return refusal;
		}
		int soldiers = army.squads.stream().mapToInt(squad -> squad.members.size()).sum();
		List<Vec3d> places = places(ground, target, soldiers);
		if (places.size() < soldiers) {
			return Optional.of(NO_DRY_PLACE);
		}
		Map<Craft, List<Squad>> seats = seats(state, catalog, army, target, Kind.DROP);
		if (seats.isEmpty()) {
			return Optional.of(NO_PLANE);
		}
		int first = 0;
		for (Map.Entry<Craft, List<Squad>> plane : seats.entrySet()) {
			int count = plane.getValue().stream().mapToInt(squad -> squad.members.size()).sum();
			Drop drop = new Drop(army.id, plane.getValue().stream().map(squad -> squad.id).toList(),
				places.subList(first, first + count));
			first += count;
			if (Missions.drop(state, catalog, plane.getKey(), Kind.DROP, target, drop, tick) != Missions.Result.GIVEN) {
				seats.keySet().forEach(craft -> craft.mission = null);
				return Optional.of(NO_PLANE);
			}
		}
		Marches.stop(army);
		army.squads.forEach(squad -> squad.report = new SquadReport(SquadReport.State.MOVING, ""));
		return Optional.empty();
	}

	public static Optional<String> pickUp(CivWorldState state, MilitaryCatalog catalog, Army army, Ground ground,
			long tick) {
		Optional<Vec3d> middle = Battles.middle(soldiers(army));
		if (isBusy(army) || middle.isEmpty()) {
			return Optional.of(BUSY);
		}
		Map<Craft, List<Squad>> seats = seats(state, catalog, army, middle.get(), Kind.PICK_UP);
		if (seats.isEmpty()) {
			return Optional.of(NO_PLANE);
		}
		Ground open = LandingGround.of(state, army.kingdomId, ground);
		Map<Craft, Vec3d> landings = new LinkedHashMap<>();
		for (Craft craft : seats.keySet()) {
			Optional<Vec3d> place = catalog.unit(craft.typeId)
				.flatMap(type -> HoverMovement.landing(open, middle.get(), type));
			if (place.isEmpty()) {
				return Optional.of(NO_DRY_PLACE);
			}
			landings.put(craft, place.get());
		}
		seats.forEach((craft, squads) -> {
			Drop drop = new Drop(army.id, squads.stream().map(squad -> squad.id).toList(), List.of());
			Missions.drop(state, catalog, craft, Kind.PICK_UP, landings.get(craft), drop, tick);
		});
		Marches.stop(army);
		return Optional.empty();
	}

	static boolean waits(CivWorldState state, Craft craft) {
		return Armies.byId(state, craft.mission.drop().armyId()).filter(army -> !isBusy(army))
			.flatMap(army -> Battles.middle(soldiers(army)))
			.filter(place -> way(place, craft.mission.target()) <= RADIUS).isPresent();
	}

	public static void board(CivWorldState state, Craft craft) {
		if (waits(state, craft)) {
			craft.mission = craft.mission.boarded();
		}
	}

	static void getOff(CivWorldState state, Craft craft, Vec3d ground) {
		List<Squad> squads = passengers(state, craft);
		for (Squad squad : squads) {
			squad.aboard = false;
			for (int i = 0; i < squad.members.size(); i++) {
				squad.members.get(i).position = ground.add(new Vec3d(i % SPACE, 0, i / SPACE + 1));
			}
			order(squad, Order.HOLD, ground, state.lastTick);
		}
	}

	private static boolean isBusy(Army army) {
		return army.garrison || army.isAboard() || army.isInTheAir() || army.landing != null
			|| Marches.inTheNether(army);
	}

	private static Optional<String> refusal(CivWorldState state, MilitaryCatalog catalog, Army army, Vec3d target) {
		if (isBusy(army) || Battles.battleOf(state, army.id).isPresent()) {
			return Optional.of(BUSY);
		}
		if (!jumps(catalog, army)) {
			return Optional.of(NOT_PARATROOPERS);
		}
		return isOverAnAlly(state, army.kingdomId, target) ? Optional.of(OVER_AN_ALLY) : Optional.empty();
	}

	public static boolean jumps(MilitaryCatalog catalog, Army army) {
		return !army.squads.isEmpty() && army.squads.stream().allMatch(squad -> jumps(catalog, squad));
	}

	public static boolean jumps(MilitaryCatalog catalog, Squad squad) {
		return catalog.unit(squad.unitId).filter(AirDrop::jumps).isPresent();
	}

	public static boolean jumps(UnitType type) {
		return type.ai().parameters().containsKey(JUMPS);
	}

	private static boolean isOverAnAlly(CivWorldState state, int kingdomId, Vec3d target) {
		return state.villages.stream()
			.filter(village -> Missions.middle(village).subtract(target).horizontalLength() <= village.buildRadius)
			.flatMap(village -> Kingdoms.of(state, village.id).stream())
			.anyMatch(owner -> owner.id != kingdomId && !Wars.atWar(state, kingdomId, owner.id));
	}

	private static Map<Craft, List<Squad>> seats(CivWorldState state, MilitaryCatalog catalog, Army army, Vec3d target,
			Kind kind) {
		Map<Craft, List<Squad>> seats = new LinkedHashMap<>();
		List<Squad> waiting = new ArrayList<>(army.squads);
		Optional<Vec3d> middle = Battles.middle(soldiers(army));
		for (Craft craft : state.military.crafts) {
			if (waiting.isEmpty()) {
				break;
			}
			if (craft.kingdomId != army.kingdomId
					|| kind == Kind.DROP && !isAtTheAirfield(state, catalog, craft, middle)
					|| Missions.check(state, catalog, craft, kind, target) != Missions.Result.GIVEN) {
				continue;
			}
			double room = catalog.unit(craft.typeId)
				.map(type -> type.ai().parameters().getOrDefault(SOLDIERS, 0.0)).orElse(0.0);
			List<Squad> passengers = new ArrayList<>();
			for (Squad squad : waiting) {
				if (squad.members.size() <= room) {
					passengers.add(squad);
					room -= squad.members.size();
				}
			}
			if (!passengers.isEmpty()) {
				waiting.removeAll(passengers);
				seats.put(craft, passengers);
			}
		}
		return waiting.isEmpty() ? seats : Map.of();
	}

	private static boolean isAtTheAirfield(CivWorldState state, MilitaryCatalog catalog, Craft craft,
			Optional<Vec3d> army) {
		return army.isPresent() && catalog.unit(craft.typeId).flatMap(type -> Airfield.homeOf(state, craft, type))
			.filter(field -> field.strip().start().subtract(army.get()).horizontalLength() <= AT_THE_AIRFIELD).isPresent();
	}

	private static List<Soldier> soldiers(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
	}

	public static Optional<String> feed(CivWorldState state, MilitaryCatalog catalog, Army army, long tick) {
		Optional<Vec3d> place = Battles.middle(soldiers(army));
		if (place.isEmpty() || army.garrison || army.isAboard() || army.isInTheAir() || Marches.inTheNether(army)) {
			return Optional.of(BUSY);
		}
		Drop drop = new Drop(army.id, List.of(), List.of());
		boolean flies = state.military.crafts.stream().filter(craft -> craft.kingdomId == army.kingdomId)
			.anyMatch(craft -> Missions.drop(state, catalog, craft, Kind.FEED, place.get(), drop, tick)
				== Missions.Result.GIVEN);
		return flies ? Optional.empty() : Optional.of(NO_PLANE);
	}

	static Optional<Vec3d> placeOfTheArmy(CivWorldState state, Mission mission) {
		return Armies.byId(state, mission.drop().armyId()).filter(army -> !army.isAboard())
			.flatMap(army -> Battles.middle(soldiers(army)));
	}

	static void deliver(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		Mission mission = craft.mission;
		catalog.unit(craft.typeId).flatMap(type -> Airfield.homeOf(state, craft, type)).ifPresent(field -> {
			long eaten = Armies.byId(state, mission.drop().armyId())
				.filter(army -> placeOfTheArmy(state, mission)
					.filter(place -> place.subtract(mission.target()).horizontalLength() <= FED).isPresent())
				.map(army -> Supply.feed(field.village(), army, catalog, mission.cargo())).orElse(0L);
			field.village().food += mission.cargo() - eaten;
		});
		craft.mission = mission.unloaded();
	}

	public static List<Squad> passengers(CivWorldState state, Craft craft) {
		return craft.mission == null || !craft.mission.hasPassengers() ? List.of() : craft.mission.drop().squads().stream()
			.flatMap(id -> Armies.squad(state, id).stream()).toList();
	}

	static void release(CivWorldState state, Craft craft) {
		jump(state, craft, craft.mission.drop().places());
	}

	public static void release(CivWorldState state, Craft craft, Ground ground) {
		List<Vec3d> planned = craft.mission.drop().places();
		List<Vec3d> seen = places(ground, craft.mission.target(), planned.size());
		jump(state, craft, seen.isEmpty() ? planned : seen);
	}

	private static void jump(CivWorldState state, Craft craft, List<Vec3d> places) {
		int first = 0;
		for (Squad squad : passengers(state, craft)) {
			List<Vec3d> own = new ArrayList<>();
			for (int i = 0; i < squad.members.size(); i++) {
				own.add(places.get((first + i) % places.size()));
			}
			first += squad.members.size();
			squad.aboard = false;
			squad.fall = Fall.begin(own, places.getFirst());
			for (int i = 0; i < squad.members.size(); i++) {
				squad.members.get(i).position = squad.fall.placeAt(i, state.lastTick);
			}
		}
		craft.mission = craft.mission.with(Drop.NONE);
	}

	public static void step(CivWorldState state, long tick, long ticks) {
		Map<Integer, Craft> carriers = new HashMap<>();
		state.military.crafts.stream().filter(craft -> craft.mission != null && craft.mission.hasPassengers())
			.forEach(craft -> craft.mission.drop().squads().forEach(id -> carriers.put(id, craft)));
		for (Army army : state.military.armies) {
			for (Squad squad : army.squads) {
				Craft carrier = carriers.get(squad.id);
				if (army.landing == null) {
					squad.aboard = carrier != null;
				}
				if (carrier != null) {
					squad.members.forEach(soldier -> soldier.position = carrier.motion.position());
				} else if (squad.fall != null) {
					fall(state, army, squad, tick, ticks);
				}
			}
		}
	}

	private static void fall(CivWorldState state, Army army, Squad squad, long tick, long ticks) {
		Fall fall = squad.fall.from(tick);
		squad.fall = fall;
		if (!fall.landed()) {
			for (int i = 0; i < squad.members.size(); i++) {
				Soldier soldier = squad.members.get(i);
				Vec3d place = fall.placeAt(i, tick);
				if (!army.bodied || soldier.position.y() > place.y() + LATE) {
					soldier.position = place;
				}
			}
			if (fall.heightAt(tick) == 0) {
				squad.fall = fall.down();
				order(squad, Order.MOVE, fall.meeting(), tick);
				squad.report = new SquadReport(SquadReport.State.MOVING, "");
			}
			return;
		}
		boolean isOver = tick - fall.sinceTick() > LONGEST_FALL || Battles.battleOf(state, army.id).isPresent();
		if (!isOver && !army.bodied) {
			squad.members.forEach(soldier -> soldier.position = walk(soldier.position, fall.meeting(), ticks));
		}
		boolean haveMet = squad.members.stream().allMatch(soldier -> way(soldier.position, fall.meeting()) <= MEETING);
		if (isOver || haveMet) {
			squad.fall = null;
			order(squad, Order.HOLD, fall.meeting(), tick);
			squad.report = SquadReport.IN_POSITION;
		}
	}

	private static void order(Squad squad, String type, Vec3d place, long tick) {
		squad.order = Order.of(type, new OrderTarget.Place(place), squad.order.giver(), tick);
	}

	private static Vec3d walk(Vec3d from, Vec3d meeting, long ticks) {
		double way = way(from, meeting);
		return way <= MEETING / 2 ? from : from.lerp(meeting, Math.min(1, Marches.WALKING_SPEED * ticks / way));
	}

	private static double way(Vec3d from, Vec3d to) {
		return to.subtract(from).horizontalLength();
	}
}
