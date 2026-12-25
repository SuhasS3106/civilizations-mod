package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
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
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Voyages;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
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
			.filter(a -> !a.garrison && !a.isAboard() && Battles.battleOf(state, a.id).isEmpty());
		army.ifPresent(a -> {
			a.march = march;
			a.squads.forEach(squad -> lead(squad, march, giver, state.lastTick));
		});
		return army.isPresent();
	}

	public static void stop(Army army) {
		army.march = null;
		army.squads.forEach(squad -> {
			Vec3d place = Battles.middle(squad.members).orElse(Vec3d.ZERO);
			squad.order = Order.of(Order.HOLD, new OrderTarget.Place(place), squad.order.giver(), squad.order.tick());
			squad.formation = Order.NO_FORMATION;
			squad.report = SquadReport.IN_POSITION;
		});
	}

	public static void advance(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		for (Army army : state.military.armies) {
			if (army.march == null || Battles.battleOf(state, army.id).isPresent()) {
				continue;
			}
			if (army.isAboard()) {
				army.march = army.march.walk(speedAtSea(state, army, catalog) * ticks);
				if (army.isAboard()) {
					placeOnTheShips(state, army, catalog);
				} else {
					placeInAColumn(army);
				}
			} else if (army.bodied) {
				followTheLeader(army);
			} else {
				double speed = Math.min(speed(army, catalog), craftSpeed(state, army, catalog));
				March next = army.march.walk(speed * ticks);
				if (TownEntry.isShut(state, army, army.march.place(army.march.done()), next.place(next.done()))) {
					stop(army);
					continue;
				}
				army.march = next;
				placeInAColumn(army);
			}
			if (army.march.arrived()) {
				arrive(army);
			} else {
				army.squads.forEach(squad -> lead(squad, army.march, squad.order.giver(), squad.order.tick()));
			}
		}
	}

	private static double speed(Army army, MilitaryCatalog catalog) {
		double slowest = army.squads.stream()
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
				.mapToDouble(type -> type.movement().speed() * CraftParts.speedFactor(craft)))
			.filter(speed -> speed > 0)
			.min().orElse(Double.MAX_VALUE);
	}

	private static double speedAtSea(CivWorldState state, Army army, MilitaryCatalog catalog) {
		if (army.march.way() == March.Way.BOAT) {
			return WALKING_SPEED;
		}
		return Voyages.ships(state, catalog, army).stream()
			.flatMapToDouble(ship -> catalog.unit(ship.typeId).stream()
				.mapToDouble(type -> type.movement().speed() * CraftParts.speedFactor(ship)))
			.filter(speed -> speed > 0)
			.min().orElse(WALKING_SPEED);
	}

	private static void placeOnTheShips(CivWorldState state, Army army, MilitaryCatalog catalog) {
		List<Craft> ships = Voyages.ships(state, catalog, army);
		Vec3d place = army.march.place(army.march.done());
		Vec3d side = Formations.right(Formations.yaw(place, army.march.place(army.march.done() + 1))).scale(SHIP_SPACE);
		army.squads.forEach(squad -> squad.members.forEach(soldier ->
			soldier.position = place.add(side.scale(Voyages.shipOf(ships, squad, soldier)))));
	}

	private static void followTheLeader(Army army) {
		Optional<Soldier> leader = army.squads.stream()
			.flatMap(squad -> Optional.ofNullable(squad.leader).flatMap(squad::member).stream())
			.findFirst();
		if (leader.isEmpty()) {
			return;
		}
		double ahead = army.march.ahead(AHEAD);
		if (army.march.place(ahead).subtract(leader.get().position).horizontalLength() <= REACHED) {
			army.march = army.march.at(ahead);
		}
	}

	private static void placeInAColumn(Army army) {
		int index = 0;
		for (Squad squad : army.squads) {
			for (Soldier soldier : squad.members) {
				double behind = index / ROW_WIDTH * ROW;
				Vec3d place = army.march.place(army.march.behind(behind));
				double yaw = Formations.yaw(place, army.march.place(army.march.done() + 1));
				double side = (index % ROW_WIDTH - 0.5) * ROW;
				soldier.position = place.add(Formations.right(yaw).scale(side));
				index++;
			}
		}
	}

	private static void lead(Squad squad, March march, Order.Giver giver, long tick) {
		Vec3d next = march.place(march.ahead(AHEAD));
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
