package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.Prisoners;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.SavedReport;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarScore;
import io.github.suhass3106.civilizations.sim.military.Fatigue;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Experience;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Morale.MoraleInput;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.news.BattleNews;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class Battles {
	public static final int SERVER_LIMIT = 320;
	public static final double JOIN_DISTANCE = 64;
	private static final double APART = 4;
	private static final double SMALLEST_GAP = 8;
	private static final double LARGEST_GAP = 48;

	private Battles() {
	}

	public static Battle start(CivWorldState state, BattleRules rules, Army first, Army second, Vec3d place, long step) {
		int id = state.military.newId();
		Battle battle = new Battle(id, new BattleSide(List.of(first.id), List.of()),
			new BattleSide(List.of(second.id), List.of()), place, step, Dice.mix(id));
		state.military.battles.add(battle);
		state.military.armies.stream()
			.filter(army -> !army.garrison && !army.isAboard() && !Marches.inTheNether(army))
			.filter(army -> position(army).filter(at -> at.subtract(place).length() <= JOIN_DISTANCE).isPresent())
			.forEach(army -> join(state, battle, army));
		measureTheGap(state, rules, battle);
		battle.placedStep = areApart(state, battle) ? step : Battle.NEVER;
		BattleNews.started(state, rules.catalog(), battle, step * FarBattle.STEP_TICKS);
		return battle;
	}

	private static boolean areApart(CivWorldState state, Battle battle) {
		Optional<Vec3d> first = middle(soldiers(state, battle, 0));
		Optional<Vec3d> second = middle(soldiers(state, battle, 1));
		return first.isPresent() && second.isPresent()
			&& first.get().subtract(second.get()).horizontalLength() >= APART;
	}

	public static Optional<Vec3d> middle(List<Soldier> soldiers) {
		int size = soldiers.size();
		if (size == 0) {
			return Optional.empty();
		}
		double x = 0;
		double y = 0;
		double z = 0;
		for (int i = 0; i < size; i++) {
			Vec3d pos = soldiers.get(i).position;
			x += pos.x();
			y += pos.y();
			z += pos.z();
		}
		double inv = 1.0 / size;
		return Optional.of(new Vec3d(x * inv, y * inv, z * inv));
	}

	public static boolean join(CivWorldState state, Battle battle, Army army) {
		if (battleOf(state, army.id).isPresent()) {
			return false;
		}
		for (int side = 0; side < 2; side++) {
			if (has(state, battle, side, army, Relation.ENEMY) && !has(state, battle, 1 - side, army, Relation.ENEMY)) {
				BattleSide joined = battle.sides.get(1 - side);
				List<Integer> armies = new ArrayList<>(joined.armyIds());
				armies.add(army.id);
				battle.sides.set(1 - side, new BattleSide(armies, joined.reserveSquadIds()));
				return true;
			}
		}
		return false;
	}

	private static boolean has(CivWorldState state, Battle battle, int side, Army army, Relation relation) {
		return state.military.armies.stream()
			.filter(other -> battle.sides.get(side).armyIds().contains(other.id))
			.anyMatch(other -> Sides.relation(state, army.kingdomId, other.kingdomId) == relation);
	}

	public static Optional<Battle> battleOf(CivWorldState state, int armyId) {
		return state.military.battles.stream()
			.filter(battle -> battle.sides.stream().anyMatch(side -> side.armyIds().contains(armyId)))
			.findFirst();
	}

	private static Optional<Vec3d> position(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).findFirst().map(soldier -> soldier.position);
	}

	private static void measureTheGap(CivWorldState state, BattleRules rules, Battle battle) {
		Optional<WeaponType> longest = battle.sides.stream()
			.flatMap(side -> Line.squads(state, side).stream())
			.flatMap(squad -> weapons(rules.catalog(), squad))
			.filter(weapon -> weapon.weaponClass() != WeaponClass.CLOSE_COMBAT)
			.max(Comparator.comparingDouble(WeaponType::reach));
		WeaponClass weaponClass = longest.map(WeaponType::weaponClass).orElse(WeaponClass.CLOSE_COMBAT);
		battle.gap = Math.clamp(longest.map(WeaponType::reach).orElse(0.0) - FarBattle.SUPPORT_DEPTH, SMALLEST_GAP,
			LARGEST_GAP);
		double steps = rules.calibration().of(weaponClass, battle.ground).closingTicks() / FarBattle.STEP_TICKS;
		battle.closingSpeed = battle.gap / steps / 2;
	}

	private static Stream<WeaponType> weapons(MilitaryCatalog catalog, Squad squad) {
		return catalog.unit(squad.unitId).map(UnitType::weapons).orElse(List.of()).stream()
			.flatMap(id -> catalog.weapon(id).stream());
	}

	public static List<BattleReport> advance(CivWorldState state, BattleRules rules, long step) {
		return advance(state, rules, step, WorkBudget.unlimited());
	}

	public static List<BattleReport> advance(CivWorldState state, BattleRules rules, long step, WorkBudget budget) {
		if (state.military.battles.isEmpty()) {
			return List.of();
		}
		List<BattleReport> reports = new ArrayList<>();
		long begin = System.nanoTime();
		List<Battle> active = state.military.battles.size() == 1
			? List.of(state.military.battles.getFirst()) : List.copyOf(state.military.battles);
		int[] wantedCounts = new int[active.size()];
		int totalWanted = 0;
		for (int i = 0; i < active.size(); i++) {
			wantedCounts[i] = wanted(state, rules, active.get(i));
			totalWanted += wantedCounts[i];
		}
		double share = totalWanted <= rules.serverLimit() ? 1 : (double) rules.serverLimit() / totalWanted;
		for (int i = 0; i < active.size(); i++) {
			Battle battle = active.get(i);
			if (battle.near) {
				battle.doneStep = step;
				HelpRequests.step(state, rules.catalog(), battle, step * FarBattle.STEP_TICKS);
				continue;
			}
			int limit = (int) (wantedCounts[i] * share);
			while (battle.doneStep < step && !budget.isUsed()) {
				HelpRequests.step(state, rules.catalog(), battle, (battle.doneStep + 1) * FarBattle.STEP_TICKS);
				BattleReport report = FarBattle.step(battle, state, rules.catalog(), rules.calibration(),
					battle.doneStep + 1, limit);
				long now = System.nanoTime();
				budget.use(now - begin);
				begin = now;
				if (report.over()) {
					end(state, battle, report);
					BattleNews.ended(state, rules.catalog(), battle, report, battle.doneStep * FarBattle.STEP_TICKS);
					reports.add(report);
					break;
				}
			}
		}
		return reports;
	}

	public static Optional<BattleReport> settleNear(CivWorldState state, Battle battle) {
		return settleNear(state, battle, false);
	}

	public static Optional<BattleReport> settleNear(CivWorldState state, Battle battle, boolean quiet) {
		return settleNear(state, battle, quiet, battle.doneStep * FarBattle.STEP_TICKS);
	}

	public static Optional<BattleReport> settleNear(CivWorldState state, Battle battle, boolean quiet, long tick) {
		for (BattleSide side : battle.sides) {
			for (Squad squad : Line.squads(state, side)) {
				if (Morale.state(squad.morale) == Morale.State.BROKEN) {
					squad.members.stream().filter(Line::fights).forEach(m -> m.state = SoldierState.BROKEN);
				}
			}
		}
		boolean firstIsBeaten = able(state, battle, 0).isEmpty();
		boolean secondIsBeaten = able(state, battle, 1).isEmpty();
		if (!firstIsBeaten && !secondIsBeaten) {
			if (quiet) {
				battle.quietSteps++;
				long lastHurt = battle.lastHurtTick == Battle.NEVER ? battle.startStep * FarBattle.STEP_TICKS : battle.lastHurtTick;
				if (battle.quietSteps >= FarBattle.STALEMATE_STEPS || tick - lastHurt >= FarBattle.STALEMATE_TICKS) {
					BattleReport report = new BattleReport(BattleReport.NOBODY, battle.dead, battle.missing,
						(int) (battle.doneStep - battle.startStep), BattleReport.STALEMATE);
					end(state, battle, report);
					return Optional.of(report);
				}
			} else {
				battle.quietSteps = 0;
				battle.lastHurtTick = tick;
			}
			return Optional.empty();
		}
		boolean both = firstIsBeaten && secondIsBeaten;
		BattleReport report = new BattleReport(both ? BattleReport.NOBODY : firstIsBeaten ? 1 : 0, battle.dead,
			battle.missing, (int) (battle.doneStep - battle.startStep),
			both ? BattleReport.BOTH_BEATEN : BattleReport.BEATEN);
		end(state, battle, report);
		return Optional.of(report);
	}

	public static List<Soldier> front(CivWorldState state, BattleRules rules, Battle battle, int side,
			Predicate<SoldierId> alreadyThere) {
		List<List<Soldier>> able = List.of(able(state, battle, 0), able(state, battle, 1));
		int limit = (int) (wanted(state, rules, battle) * share(state, rules));
		int places = FarBattle.places(able.get(0).size(), able.get(1).size(), limit)[side];
		return able.get(side).stream()
			.sorted(Comparator.comparing((Soldier soldier) -> !alreadyThere.test(soldier.id)))
			.limit(places)
			.toList();
	}

	public static List<Soldier> able(CivWorldState state, Battle battle, int side) {
		return Line.squads(state, battle.sides.get(side)).stream()
			.filter(Line::fights)
			.flatMap(squad -> squad.members.stream())
			.filter(Line::fights)
			.toList();
	}

	public static List<Soldier> soldiers(CivWorldState state, Battle battle, int side) {
		return Line.squads(state, battle.sides.get(side)).stream().flatMap(squad -> squad.members.stream()).toList();
	}

	static double share(CivWorldState state, BattleRules rules) {
		int wanted = state.military.battles.stream().mapToInt(battle -> wanted(state, rules, battle)).sum();
		return wanted <= rules.serverLimit() ? 1 : (double) rules.serverLimit() / wanted;
	}

	private static int wanted(CivWorldState state, BattleRules rules, Battle battle) {
		int soldiers = 0;
		for (BattleSide side : battle.sides) {
			for (Squad squad : Line.squads(state, side)) {
				soldiers += Line.fights(squad) ? squad.members.size() : 0;
			}
		}
		return Math.min(rules.frontLimit(), soldiers);
	}

	private static Optional<Integer> kingdom(CivWorldState state, BattleSide side) {
		return state.military.armies.stream().filter(army -> side.armyIds().contains(army.id))
			.map(army -> army.kingdomId).findFirst();
	}

	public static List<Integer> kingdoms(CivWorldState state, BattleSide side) {
		return state.military.armies.stream().filter(army -> side.armyIds().contains(army.id))
			.map(army -> army.kingdomId).distinct().toList();
	}

	private static void save(CivWorldState state, Battle battle, BattleReport report) {
		long tick = Math.max(state.lastTick, battle.doneStep * FarBattle.STEP_TICKS);
		for (int side = 0; side < 2; side++) {
			List<Integer> own = kingdoms(state, battle.sides.get(side));
			int losses = (int) battle.dead.stream()
				.filter(soldier -> Kingdoms.of(state, soldier.villageId()).filter(k -> own.contains(k.id)).isPresent())
				.count();
			int winner = report.winnerSide() == BattleReport.NOBODY ? SavedReport.NOBODY
				: report.winnerSide() == side ? SavedReport.OWN : SavedReport.ENEMY;
			String enemy = kingdoms(state, battle.sides.get(1 - side)).stream()
				.flatMap(id -> Kingdoms.byId(state, id).stream()).map(kingdom -> kingdom.name).findFirst().orElse("");
			own.stream().flatMap(id -> Kingdoms.byId(state, id).stream()).filter(Kingdom::playerRuled)
				.forEach(kingdom -> state.military.records.addReport(new SavedReport(battle.id, kingdom.id, tick,
					report.reason(), winner, losses, battle.dead.size() - losses, enemy)));
		}
	}

	private static void end(CivWorldState state, Battle battle, BattleReport report) {
		save(state, battle, report);
		state.military.battles.remove(battle);
		for (int side = 0; side < 2; side++) {
			if (side != report.winnerSide()) {
				battle.sides.get(side).armyIds().stream().flatMap(id -> Armies.byId(state, id).stream())
					.filter(army -> army.march != null).forEach(Marches::stop);
			}
		}
		if (report.reason().equals(BattleReport.STALEMATE)) {
			long tick = Math.max(state.lastTick, battle.doneStep * FarBattle.STEP_TICKS);
			long until = tick + Fatigue.DAY;
			for (int a : battle.sides.get(0).armyIds()) {
				for (int b : battle.sides.get(1).armyIds()) {
					state.military.records.stalemates.removeIf(st -> st.matches(a, b));
					state.military.records.stalemates.add(new WarRecords.Stalemate(a, b, until));
				}
			}
			for (BattleSide side : battle.sides) {
				for (Squad squad : Line.squads(state, side)) {
					if (squad.order.type().equals(Order.ATTACK)) {
						Vec3d pos = squad.members.isEmpty() ? battle.place : squad.members.getFirst().position;
						squad.order = Order.of(Order.HOLD, new OrderTarget.Place(pos), squad.order.giver(), tick);
					}
				}
			}
		}
		if (report.winnerSide() == BattleReport.NOBODY) {
			return;
		}
		Optional<Integer> winner = kingdom(state, battle.sides.get(report.winnerSide()));
		kingdom(state, battle.sides.get(1 - report.winnerSide())).ifPresent(loser ->
			winner.ifPresent(id -> WarScore.add(state, id, loser, WarScore.BATTLE)));
		winner.ifPresent(id -> Prisoners.take(state, id, battle.sides.get(1 - report.winnerSide()).armyIds(),
			able(state, battle, report.winnerSide()).size()));
		for (Squad squad : Line.squads(state, battle.sides.get(report.winnerSide()))) {
			if (Line.fights(squad)) {
				Morale.apply(squad, new MoraleInput(0, false, false, false, true, false, 1));
				Experience.win(squad);
				squad.report = new SquadReport(SquadReport.State.DONE, "won");
			}
		}
	}
}
