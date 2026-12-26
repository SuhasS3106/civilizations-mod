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
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

final class Helpers {
	static final double WALK = 64;

	private record Helper(int id, UnitType type, Vec3d place, boolean walks, boolean flies) {
	}

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Battle battle;
	private final int side;
	private final boolean friendsAreNear;
	private final Map<Integer, Craft> crafts = new HashMap<>();
	private final Set<Integer> busy = new HashSet<>();
	private final List<Helper> free = new ArrayList<>();

	Helpers(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, boolean friendsAreNear) {
		this.state = state;
		this.catalog = catalog;
		this.battle = battle;
		this.side = side;
		this.friendsAreNear = friendsAreNear;
		state.military.crafts.forEach(craft -> crafts.put(craft.id, craft));
		for (HelpRequest request : battle.requests) {
			busy.add(request.squadId());
			request.answeredBy().ifPresent(busy::add);
		}
	}

	Helpers findTheFree() {
		state.military.armies.stream().filter(this::belongs).flatMap(army -> army.squads.stream()).forEach(this::addSquad);
		state.military.crafts.stream().filter(craft -> !busy.contains(craft.id) && waits(craft)).forEach(craft ->
			catalog.unit(craft.typeId).filter(Helpers::helps).ifPresent(type ->
				free.add(new Helper(craft.id, type, craft.motion.position(), false, true))));
		return this;
	}

	private void addSquad(Squad squad) {
		Optional<UnitType> type = busy.contains(squad.id) ? Optional.empty()
			: catalog.unit(squad.unitId).filter(Helpers::helps);
		if (type.isPresent() && isAble(squad)) {
			Vec3d place = craft(squad).map(craft -> craft.motion.position()).orElseGet(() -> BattlefieldView.place(squad));
			free.add(new Helper(squad.id, type.get(), place, squad.crafts.isEmpty(), false));
		}
	}

	Optional<Integer> takeNearest(HelpRequest request, Predicate<UnitType> hurtsTheTarget) {
		Optional<Helper> nearest = free.stream()
			.filter(helper -> helper.type.ai().answers().contains(request.target()) && hurtsTheTarget.test(helper.type))
			.filter(helper -> away(helper, request) <= reach(helper, request))
			.min(Comparator.comparingDouble((Helper helper) -> away(helper, request)).thenComparingInt(Helper::id));
		nearest.ifPresent(free::remove);
		return nearest.map(Helper::id);
	}

	boolean canContinue(int helperId) {
		Craft craft = crafts.get(helperId);
		return craft != null ? waits(craft) : Armies.squad(state, helperId).filter(this::isAble).isPresent();
	}

	private static boolean helps(UnitType type) {
		return !type.ai().answers().isEmpty();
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

	private Optional<Craft> craft(Squad squad) {
		return squad.crafts.stream().map(crafts::get).filter(craft -> craft != null && !craft.crew.isEmpty()).findFirst();
	}

	private double reach(Helper helper, HelpRequest request) {
		if (helper.flies) {
			return Missions.ALARM;
		}
		if (helper.walks || request.target() == HelpRequest.Target.OBSTACLE) {
			return WALK;
		}
		return helper.type.weapons().stream().flatMap(id -> catalog.weapon(id).stream())
			.filter(weapon -> !weapon.heavy() || request.target() != HelpRequest.Target.SOLDIERS || !friendsAreNear)
			.mapToDouble(WeaponType::reach).max().orElse(-1);
	}

	private static double away(Helper helper, HelpRequest request) {
		return helper.place.subtract(request.place()).horizontalLength();
	}
}
