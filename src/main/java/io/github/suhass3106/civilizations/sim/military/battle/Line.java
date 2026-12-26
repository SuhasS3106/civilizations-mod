package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Fighter.Task;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategies;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderKind;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class Line {
	private static final double WEAK = 0.3;
	private static final int STEPS_FOR_A_PASS = 10;
	private static final Set<OrderKind> ADVANCING = Set.of(OrderKind.FIGHT, OrderKind.GO);

	final List<Squad> squads = new ArrayList<>();
	final List<Fighter> front = new ArrayList<>();
	final List<Fighter> support = new ArrayList<>();
	final List<Fighter> crafts = new ArrayList<>();
	boolean advances;
	private int visitors;

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Battle battle;
	private final long step;
	private final Map<String, Optional<WeaponType>> shots = new HashMap<>();
	private final Map<String, CombatValues> combat = new HashMap<>();
	private final Map<String, Loadout> loadouts = new HashMap<>();

	private Line(CivWorldState state, MilitaryCatalog catalog, Battle battle, long step) {
		this.state = state;
		this.catalog = catalog;
		this.battle = battle;
		this.step = step;
	}

	static Line of(CivWorldState state, MilitaryCatalog catalog, Battle battle, int side, long step, int places) {
		Line line = new Line(state, catalog, battle, step);
		line.collect(squads(state, battle.sides.get(side)), places);
		if (!battle.requests.isEmpty()) {
			line.help(side);
		}
		line.protectTheGuns();
		return line;
	}

	private void protectTheGuns() {
		if (soldiers() > 0) {
			crafts.stream().filter(craft -> craft.zone == Zone.FRONT && craft.craftType.distance() > 0)
				.forEach(craft -> craft.zone = Zone.REAR);
		}
	}

	static List<Squad> squads(CivWorldState state, BattleSide side) {
		List<Squad> squads = new ArrayList<>();
		List<Squad> reserve = new ArrayList<>();
		for (int armyId : side.armyIds()) {
			Armies.byId(state, armyId).ifPresent(army -> army.squads.forEach(squad ->
				(side.reserveSquadIds().contains(squad.id) ? reserve : squads).add(squad)));
		}
		squads.addAll(reserve);
		return squads;
	}

	static boolean fights(Squad squad) {
		return !squad.inactive && !squad.aboard && !squad.rides && !squad.falls()
			&& !squad.order.type().equals(Order.RETREAT)
			&& squad.morale >= squad.order.limits().retreatMorale()
			&& Morale.state(squad.morale) != Morale.State.BROKEN;
	}

	static boolean fights(Soldier soldier) {
		return soldier.state == SoldierState.READY || soldier.state == SoldierState.WOUNDED;
	}

	private static boolean walksAround(Squad squad) {
		return squad.order.type().equals(Order.MOVE) && squad.order.formation().equals(Strategies.AROUND);
	}

	private void collect(List<Squad> all, int places) {
		List<Fighter> weak = new ArrayList<>();
		boolean othersFight = all.stream().anyMatch(squad -> fights(squad) && !walksAround(squad));
		for (Squad squad : all) {
			if (!fights(squad) || othersFight && walksAround(squad)) {
				continue;
			}
			squads.add(squad);
			advances |= catalog.orderKind(squad.order.type()).filter(ADVANCING::contains).isPresent();
			Set<SoldierId> crews = squad.crafts.isEmpty() ? Set.of() : addCrafts(squad);
			boolean shaken = Morale.state(squad.morale) == Morale.State.SHAKEN;
			boolean holdsBack = shaken;
			for (Soldier soldier : squad.members) {
				if (!fights(soldier) || crews.contains(soldier.id)) {
					continue;
				}
				holdsBack = shaken && !holdsBack;
				if (holdsBack) {
					continue;
				}
				if (soldier.healthPart < WEAK) {
					weak.add(fighter(squad, soldier));
				} else {
					place(fighter(squad, soldier), places);
				}
			}
		}
		weak.forEach(fighter -> place(fighter, places));
	}

	private void place(Fighter fighter, int places) {
		if (front.size() + support.size() < places) {
			(fighter.zone == Zone.FRONT ? front : support).add(fighter);
		}
	}

	private Fighter fighter(Squad squad, Soldier soldier) {
		if (soldier.combat == CombatValues.UNARMED) {
			soldier.combat = combat.computeIfAbsent(soldier.unitId, catalog::combat);
		}
		Optional<WeaponType> shot = shots.computeIfAbsent(soldier.combat.weaponId(), id -> catalog.weapon(id)
				.filter(w -> w.weaponClass() != WeaponClass.CLOSE_COMBAT))
			.filter(w -> soldier.ammunition >= w.ammunitionPerShot());
		Fighter fighter = Fighter.soldier(squad, soldier, Dice.of(battle.seed, step, soldier.id), shot);
		Loadout loadout = loadouts.computeIfAbsent(soldier.unitId, id -> Loadout.of(catalog, id));
		fighter.bayonet = loadout.bayonet();
		fighter.thrown = loadout.thrown().filter(w -> soldier.ammunition >= w.ammunitionPerShot());
		fighter.mount = catalog.unit(soldier.unitId).flatMap(unit -> unit.movement().mount());
		return fighter;
	}

	private Set<SoldierId> addCrafts(Squad squad) {
		Set<SoldierId> crews = new HashSet<>();
		for (Craft craft : state.military.crafts) {
			if (!squad.crafts.contains(craft.id)) {
				continue;
			}
			crews.addAll(craft.crew.values());
			catalog.unit(craft.typeId).filter(type -> isArmed(craft, type) && isAtTheBattle(craft, type)).ifPresent(type ->
				crafts.add(Fighter.craft(squad, craft, type, Dice.ofCraft(battle.seed, step, craft.id))));
		}
		return crews;
	}

	private boolean isAtTheBattle(Craft craft, UnitType type) {
		return type.domain() != UnitType.Domain.SEA
			|| craft.motion.position().subtract(battle.place).horizontalLength() <= type.weapons().stream()
				.flatMap(id -> catalog.weapon(id).stream()).mapToDouble(WeaponType::reach).max().orElse(0);
	}

	private static boolean isArmed(Craft craft, UnitType type) {
		return !type.weapons().isEmpty() && craft.crew.size() >= type.crew().minimum()
			&& craft.partHealth.getOrDefault("weapon", 1.0) > 0;
	}

	private void help(int side) {
		Set<Integer> own = new HashSet<>();
		squads(state, battle.sides.get(side)).forEach(squad -> own.add(squad.id));
		Set<Integer> fighting = new HashSet<>();
		squads.forEach(squad -> fighting.add(squad.id));
		HelpRequests.Targets targets = HelpRequests.Targets.of(catalog, squads(state, battle.sides.get(1 - side)));
		Map<Integer, Task> tasks = new HashMap<>();
		for (HelpRequest request : battle.requests) {
			if (request.isOpen() || !own.contains(request.squadId())) {
				continue;
			}
			int helper = request.answeredBy().getAsInt();
			tasks.put(helper, new Task(request.target(), targets.nearest(request).orElse(null)));
			if (!fighting.contains(helper)) {
				visit(helper);
			}
		}
		if (!tasks.isEmpty()) {
			for (List<Fighter> group : List.of(front, support, crafts)) {
				group.forEach(fighter -> fighter.task = tasks.get(fighter.squad.id));
			}
		}
	}

	private void visit(int helper) {
		int before = crafts.size();
		Armies.squad(state, helper).ifPresentOrElse(this::addCrafts, () -> addAircraft(helper));
		crafts.subList(before, crafts.size()).forEach(craft -> craft.visits = true);
		visitors += crafts.size() - before;
	}

	private void addAircraft(int craftId) {
		if (Math.floorMod(step + craftId, STEPS_FOR_A_PASS) != 0) {
			return;
		}
		state.military.crafts.stream().filter(craft -> craft.id == craftId).forEach(craft ->
			catalog.unit(craft.typeId).ifPresent(type -> crafts.add(Fighter.craft(
				new Squad(craftId, craft.typeId, Order.hold(craft.motion.position())), craft, type,
				Dice.ofCraft(battle.seed, step, craftId)))));
	}

	int soldiers() {
		return front.size() + support.size();
	}

	int strength() {
		return soldiers() + crafts.size() - visitors;
	}

	List<Fighter> targets(Zone zone) {
		return switch (zone) {
			case FRONT -> front;
			case SUPPORT -> support;
			default -> List.of();
		};
	}

	void addAll(List<Fighter> all) {
		all.addAll(front);
		all.addAll(support);
		all.addAll(crafts);
	}
}
