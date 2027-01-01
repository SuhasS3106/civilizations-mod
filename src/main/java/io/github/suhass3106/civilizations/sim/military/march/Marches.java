package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Horses;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftFuel;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.military.portal.NetherJourney;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class Marches {
	public static final double WALKING_SPEED = 0.2;
	public static final double HUNGRY_SPEED = 0.5;
	private static final double ROW = 1.5;
	private static final int ROW_WIDTH = 2;
	private static final double AHEAD = 24;
	private static final double REACHED = 10;
	private static final double SHIP_SPACE = 14;

	private Marches() {
	}

	public static boolean start(CivWorldState state, int armyId, March march, Order.Giver giver) {
		Optional<Army> army = Armies.byId(state, armyId)
			.filter(a -> !a.garrison && !a.isAboard() && !a.isInTheAir() && !inTheNether(a)
				&& Battles.battleOf(state, a.id).isEmpty());
		army.ifPresent(a -> {
			forgetTheLanding(a);
			a.march = march;
			a.squads.forEach(squad -> lead(squad, march, giver, state.lastTick));
		});
		return army.isPresent();
	}

	private static void forgetTheLanding(Army army) {
		if (army.landing != null && !army.landing.isAshore()) {
			army.landing = null;
		}
	}

	public static void sail(CivWorldState state, Army army, March march) {
		army.march = march;
		army.squads.forEach(squad -> lead(squad, march, Order.Giver.king(army.kingdomId), state.lastTick));
	}

	public static boolean inTheNether(Army army) {
		return army.march != null && army.march.inTheNether();
	}

	public static void stop(Army army) {
		if (inTheNether(army)) {
			army.march = army.march.untilTheNextPortal();
			return;
		}
		forgetTheLanding(army);
		army.march = null;
		army.squads.forEach(squad -> {
			Vec3d place = Armies.middle(squad.members).orElse(Vec3d.ZERO);
			squad.order = Order.of(Order.HOLD, new OrderTarget.Place(place), squad.order.giver(), squad.order.tick());
			squad.formation = Order.NO_FORMATION;
			squad.report = SquadReport.IN_POSITION;
		});
	}

	public static void advance(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		for (Army army : state.military.armies) {
			if (army.march == null || army.march.atPlatform() || Battles.battleOf(state, army.id).isPresent()) {
				continue;
			}
			if (army.isAboard() && army.waitsAtSea) {
				army.squads.forEach(squad -> squad.report = SquadReport.cannot(SeaLookout.BLOCKED));
				continue;
			}
			if (army.isAboard() && SeaBattles.isFighting(state, catalog, army)) {
				army.squads.forEach(squad -> squad.report = new SquadReport(SquadReport.State.FIGHTING, ""));
				continue;
			}
			boolean blocked = false;
			if (army.isAboard()) {
				March next = army.march.walk(speedAtSea(state, army, catalog) * ticks);
				army.march = army.landing != null && army.landing.staysAtSea() ? next.untilTheBeach() : next;
				if (army.isAboard()) {
					placeOnTheShips(state, army, catalog);
				} else {
					placeInAColumn(army);
				}
			} else if (army.bodied && !inTheNether(army)) {
				blocked = followTheLeader(state, army);
			} else {
				double speed = Math.min(speed(army, catalog), craftSpeed(state, army, catalog));
				NetherJourney journey = NetherJourney.walk(state, army.march, speed * ticks);
				if (entersAShutTown(state, army, journey.march())) {
					stop(army);
					continue;
				}
				army.march = journey.march();
				blocked = journey.blocked();
				placeInAColumn(army);
			}
			if (army.march.atPlatform()) {
				continue;
			}
			if (army.march.arrived()) {
				arrive(army);
			} else {
				army.squads.forEach(squad -> lead(squad, army.march, squad.order.giver(), squad.order.tick()));
			}
			if (blocked) {
				army.netherWaitTicks += ticks;
				if (!inTheNether(army) && army.netherWaitTicks >= Time.DAY && army.march != null) {
					army.netherWaitTicks = 0;
					army.march = March.straight(army.march.overworldPlace(), army.march.end(), 1);
					army.squads.forEach(squad -> lead(squad, army.march, squad.order.giver(), squad.order.tick()));
				} else {
					army.squads.forEach(squad -> squad.report = SquadReport.cannot(NetherJourney.BLOCKED));
				}
			} else {
				army.netherWaitTicks = 0;
			}
		}
	}

	private static boolean entersAShutTown(CivWorldState state, Army army, March next) {
		return !inTheNether(army) && !next.inTheNether()
			&& TownEntry.isShut(state, army, army.march.overworldPlace(), next.overworldPlace());
	}

	private static double speed(Army army, MilitaryCatalog catalog) {
		double slowest = army.squads.stream().filter(squad -> !squad.rides)
			.flatMapToDouble(squad -> catalog.unit(squad.unitId).stream()
				.flatMapToDouble(unit -> squad.members.stream().mapToDouble(soldier -> Horses.speed(soldier, unit))))
			.filter(speed -> speed > 0)
			.min().orElse(WALKING_SPEED);
		return army.hungryTicks > 0 ? slowest * HUNGRY_SPEED : slowest;
	}

	private static double craftSpeed(CivWorldState state, Army army, MilitaryCatalog catalog) {
		return state.military.crafts.stream()
			.filter(craft -> !craft.crew.isEmpty() && army.squads.stream().anyMatch(squad -> squad.crafts.contains(craft.id)))
			.flatMapToDouble(craft -> catalog.unit(craft.typeId).stream().filter(type -> !Voyages.isShip(type))
				.mapToDouble(type -> type.movement().speed() * CraftFuel.speedFactor(type, craft)))
			.filter(speed -> speed > 0)
			.min().orElse(Double.MAX_VALUE);
	}

	private static double speedAtSea(CivWorldState state, Army army, MilitaryCatalog catalog) {
		if (army.march.way() == March.Way.BOAT) {
			return WALKING_SPEED;
		}
		return Voyages.ships(state, catalog, army).stream()
			.flatMapToDouble(ship -> catalog.unit(ship.typeId).stream()
				.mapToDouble(type -> type.movement().speed() * CraftFuel.speedFactor(type, ship)))
			.filter(speed -> speed > 0)
			.min().orElse(WALKING_SPEED);
	}

	private static void placeOnTheShips(CivWorldState state, Army army, MilitaryCatalog catalog) {
		List<Craft> ships = Voyages.ships(state, catalog, army);
		Vec3d place = army.march.place(army.march.done());
		Vec3d side = Formations.right(place.yawTo(army.march.place(army.march.done() + 1))).scale(SHIP_SPACE);
		army.squads.forEach(squad -> squad.members.forEach(soldier ->
			soldier.position = place.add(side.scale(Voyages.shipOf(ships, squad, soldier)))));
	}

	private static boolean followTheLeader(CivWorldState state, Army army) {
		Optional<Soldier> leader = army.squads.stream()
			.flatMap(squad -> Optional.ofNullable(squad.leader).flatMap(squad::member).stream())
			.findFirst();
		if (leader.isEmpty()) {
			return false;
		}
		Vec3d place = leader.get().position;
		Optional<March.Gate> gate = army.march.nextGate();
		if (gate.filter(g -> g.before().horizontalDistance(place) <= REACHED).isPresent()) {
			NetherJourney journey = NetherJourney.to(state, army.march, army.march.at(gate.get().distance()));
			army.march = journey.march();
			return journey.blocked();
		}
		double ahead = ahead(army.march);
		if (army.march.place(ahead).horizontalDistance(place) <= REACHED) {
			army.march = army.march.at(ahead);
		}
		return false;
	}

	private static double ahead(March march) {
		double end = march.nextGate().map(gate -> gate.distance() - NetherJourney.BEFORE_A_PORTAL).orElse(march.length());
		return Math.max(march.done(), Math.min(march.ahead(AHEAD), end));
	}

	private static void placeInAColumn(Army army) {
		if (inTheNether(army)) {
			Vec3d entrance = army.march.overworldPlace();
			army.squads.forEach(squad -> squad.members.forEach(soldier -> soldier.position = entrance));
			return;
		}
		int index = 0;
		for (Squad squad : army.squads) {
			for (Soldier soldier : squad.members) {
				soldier.position = placeInTheColumn(army.march, index);
				index++;
			}
		}
	}

	public static Vec3d placeInTheColumn(March march, int index) {
		double behind = index / ROW_WIDTH * ROW;
		double lastGate = march.lastGate().map(March.Gate::distance).orElse(0.0);
		Vec3d place = march.place(Math.max(lastGate, march.behind(behind)));
		double yaw = place.yawTo(march.place(ahead(march)));
		double side = (index % ROW_WIDTH - 0.5) * ROW;
		return place.add(Formations.right(yaw).scale(side));
	}

	private static void lead(Squad squad, March march, Order.Giver giver, long tick) {
		Vec3d next = march.place(ahead(march));
		squad.order = new Order(Order.MOVE, new OrderTarget.Place(next), Formations.COLUMN, squad.order.limits(), giver,
			tick);
		squad.formation = Formations.COLUMN;
		squad.report = new SquadReport(SquadReport.State.MOVING, "");
	}

	private static void arrive(Army army) {
		Vec3d end = army.march.end();
		army.march = null;
		army.squads.forEach(squad -> {
			squad.order = Order.of(Order.HOLD, new OrderTarget.Place(end), squad.order.giver(), squad.order.tick());
			squad.formation = Order.NO_FORMATION;
			squad.report = new SquadReport(SquadReport.State.DONE, "arrived");
		});
	}
}
