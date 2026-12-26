package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

final class Helpers {
	static final double WALK = 64;

	private record Helper(int id, double distance) {
	}

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Battle battle;
	private final int side;
	private final boolean friendsAreNear;

	Helpers(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, boolean friendsAreNear) {
		this.state = state;
		this.catalog = catalog;
		this.battle = battle;
		this.side = side;
		this.friendsAreNear = friendsAreNear;
	}

	Optional<Integer> nearest(HelpRequest request) {
		Set<Integer> busy = battle.requests.stream()
			.flatMap(other -> other.answeredBy().stream().boxed()).collect(Collectors.toSet());
		battle.requests.forEach(other -> busy.add(other.squadId()));
		List<Helper> helpers = new ArrayList<>();
		for (Army army : state.military.armies) {
			if (!belongs(army)) {
				continue;
			}
			for (Squad squad : army.squads) {
				if (!busy.contains(squad.id) && isAble(squad)) {
					distance(squad, request).ifPresent(way -> helpers.add(new Helper(squad.id, way)));
				}
			}
		}
		for (Craft craft : state.military.crafts) {
			if (!busy.contains(craft.id) && waits(craft) && answers(craft.typeId, request)) {
				helpers.add(new Helper(craft.id, away(craft.motion.position(), request)));
			}
		}
		return helpers.stream().min(Comparator.comparingDouble(Helper::distance).thenComparingInt(Helper::id))
			.map(Helper::id);
	}

	boolean canContinue(int helperId) {
		return Armies.squad(state, helperId).map(this::isAble)
			.orElseGet(() -> state.military.crafts.stream().anyMatch(craft -> craft.id == helperId && waits(craft)));
	}

	private boolean belongs(Army army) {
		return battle.sides.get(side).armyIds().contains(army.id)
			|| !battle.sides.get(1 - side).armyIds().contains(army.id) && isAFleet(army) && isAFriend(army.kingdomId);
	}

	private boolean isAFleet(Army army) {
		return army.squads.stream().anyMatch(this::isAShip);
	}

	private boolean isAShip(Squad squad) {
		return !squad.crafts.isEmpty()
			&& catalog.unit(squad.unitId).filter(type -> type.domain() == Domain.SEA).isPresent();
	}

	private boolean isAFriend(int kingdomId) {
		return isOn(state, battle, side, kingdomId);
	}

	static boolean isOn(CivWorldState state, Battle battle, int side, int kingdomId) {
		return battle.sides.get(side).armyIds().stream().flatMap(id -> Armies.byId(state, id).stream())
			.map(army -> Sides.relation(state, kingdomId, army.kingdomId))
			.anyMatch(relation -> relation == Relation.SELF || relation == Relation.ALLY);
	}

	private boolean isAble(Squad squad) {
		boolean orderedByAPlayer = squad.order.giver().player().isPresent();
		return !orderedByAPlayer && !squad.inactive && !squad.broken() && !squad.members.isEmpty()
			&& !squad.order.type().equals(Order.RETREAT) && (squad.crafts.isEmpty() || craft(squad).isPresent());
	}

	private boolean waits(Craft craft) {
		return craft.mission != null && craft.mission.kind() == Mission.Kind.SUPPORT
			&& craft.mission.manoeuvre().goesOut() && !craft.steered && isAFriend(craft.kingdomId);
	}

	private boolean answers(String unitId, HelpRequest request) {
		return catalog.unit(unitId).filter(type -> type.ai().answers().contains(request.target())).isPresent();
	}

	private Optional<Craft> craft(Squad squad) {
		return state.military.crafts.stream()
			.filter(craft -> squad.crafts.contains(craft.id) && !craft.crew.isEmpty()).findFirst();
	}

	private Optional<Double> distance(Squad squad, HelpRequest request) {
		Optional<UnitType> type = catalog.unit(squad.unitId);
		if (type.isEmpty() || !answers(squad.unitId, request)) {
			return Optional.empty();
		}
		Vec3d from = craft(squad).map(craft -> craft.motion.position()).orElseGet(() -> BattlefieldView.place(squad));
		double reach = squad.crafts.isEmpty() || request.target() == HelpRequest.Target.OBSTACLE ? WALK
			: reach(type.get(), request);
		return Optional.of(away(from, request)).filter(way -> way <= reach);
	}

	private double reach(UnitType type, HelpRequest request) {
		return type.weapons().stream().flatMap(id -> catalog.weapon(id).stream())
			.filter(weapon -> !weapon.heavy() || request.target() != HelpRequest.Target.SOLDIERS || !friendsAreNear)
			.mapToDouble(WeaponType::reach).max().orElse(-1);
	}

	private static double away(Vec3d from, HelpRequest request) {
		return from.subtract(request.place()).horizontalLength();
	}
}
