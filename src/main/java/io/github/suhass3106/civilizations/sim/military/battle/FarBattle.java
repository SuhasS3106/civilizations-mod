package io.github.suhass3106.civilizations.sim.military.battle;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Losses;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.Values;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.brain.Brains;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.siege.TrenchLine;
import io.github.suhass3106.civilizations.sim.military.mind.Sweep;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.OrderKind;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class FarBattle {
	public static final int STEP_TICKS = 20;
	public static final int FRONT_LIMIT = 240;
	public static final long STALEMATE_STEPS = 180;
	public static final long STALEMATE_TICKS = 3_600;
	static final double CONTACT_GAP = 0;
	static final double SUPPORT_DEPTH = 8;
	private static final double SEA_DEPTH = 8;
	private static final double AIR_DISTANCE = 12;
	private static final double FIST = 3;
	private static final double SHOT_AT_CRAFT = 0.2;

	private record Strike(int tick, Fighter attacker, Fighter target, double damage, boolean shieldRaised, double roll,
			double gapTicks, boolean burst) {
	}

	private record CraftSearch(Zone from, boolean visits, WeaponType weapon, double damage, Line enemy,
			List<Fighter> found) {
		private boolean isFor(Fighter attacker, WeaponType wanted, double wantedDamage, Line line) {
			return enemy == line && weapon == wanted && damage == wantedDamage && from == attacker.zone
				&& visits == attacker.visits;
		}
	}

	private final Battle battle;
	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Calibration calibration;
	private final long step;
	private final Line[] lines = new Line[2];
	private final List<Strike> strikes = new ArrayList<>();
	private final Map<Squad, Integer> bullets = new IdentityHashMap<>();
	private boolean somebodyCanHit;
	private CraftSearch lastSearch;

	private FarBattle(Battle battle, CivWorldState state, MilitaryCatalog catalog, Calibration calibration, long step) {
		this.battle = battle;
		this.state = state;
		this.catalog = catalog;
		this.calibration = calibration;
		this.step = step;
	}

	public static BattleReport step(Battle battle, CivWorldState state, MilitaryCatalog catalog, Calibration calibration,
			long step) {
		return step(battle, state, catalog, calibration, step, FRONT_LIMIT);
	}

	static BattleReport step(Battle battle, CivWorldState state, MilitaryCatalog catalog, Calibration calibration,
			long step, int frontLimit) {
		return new FarBattle(battle, state, catalog, calibration, step).run(frontLimit);
	}

	static int[] places(int first, int second, int limit) {
		int total = first + second;
		if (total <= limit) {
			return new int[] {first, second};
		}
		int own = Math.clamp(Math.round((double) limit * first / total), first == 0 ? 0 : 1,
			second == 0 ? limit : Math.max(1, limit - 1));
		return new int[] {own, limit - own};
	}

	private BattleReport run(int frontLimit) {
		battle.doneStep = step;
		int[] places = places(able(0), able(1), frontLimit);
		for (int side = 0; side < 2; side++) {
			lines[side] = Line.of(state, catalog, battle, side, step, places[side]);
		}
		if (isBeaten(0) || isBeaten(1)) {
			return end();
		}
		boolean closes = close();
		plan(lines[0], lines[1]);
		plan(lines[1], lines[0]);
		if (!somebodyCanHit && !closes) {
			battle.quietSteps++;
			long tickNow = step * STEP_TICKS;
			long lastHurt = battle.lastHurtTick == Battle.NEVER ? battle.startStep * STEP_TICKS : battle.lastHurtTick;
			if (battle.quietSteps >= STALEMATE_STEPS || tickNow - lastHurt >= STALEMATE_TICKS) {
				return report(BattleReport.NOBODY, BattleReport.STALEMATE);
			}
			return report(BattleReport.NOBODY, BattleReport.PAUSED);
		}
		battle.quietSteps = 0;
		battle.lastHurtTick = step * STEP_TICKS;
		fight();
		bullets.forEach((squad, count) -> Suppression.near(squad, count, step * STEP_TICKS));
		settle(lines[0], lines[1]);
		settle(lines[1], lines[0]);
		return report(BattleReport.NOBODY, BattleReport.FIGHTING);
	}

	private int able(int side) {
		return Battles.able(state, battle, side).size();
	}

	private boolean isBeaten(int side) {
		return lines[side].strength() == 0;
	}

	private BattleReport end() {
		if (isBeaten(0) && isBeaten(1)) {
			return report(BattleReport.NOBODY, BattleReport.BOTH_BEATEN);
		}
		return report(isBeaten(0) ? 1 : 0, BattleReport.BEATEN);
	}

	private BattleReport report(int winner, String reason) {
		return new BattleReport(winner, battle.dead, battle.missing, (int) (step - battle.startStep), reason);
	}

	private boolean close() {
		if (battle.gap <= CONTACT_GAP) {
			return false;
		}
		double advancing = pace(lines[0]) + pace(lines[1]);
		battle.gap = Math.max(CONTACT_GAP, battle.gap - advancing * battle.closingSpeed);
		return lines[0].advances || lines[1].advances;
	}

	private double pace(Line line) {
		long tick = step * STEP_TICKS;
		return line.advances ? line.squads.stream()
			.mapToDouble(squad -> Suppression.stops(squad, tick) ? 0 : Suppression.speed(squad, tick)).average().orElse(1)
			: 0;
	}

	private void plan(Line own, Line enemy) {
		int melee = own.front.size();
		int targets = enemy.front.isEmpty() ? enemy.soldiers() : enemy.front.size();
		int strikers = targets == 0 ? melee
			: Reach.fighters(melee, targets, battle.frontWidth, CombatValues.UNARMED.attackInterval());
		for (int i = 0; i < melee; i++) {
			Fighter fighter = own.front.get(i);
			if (i < strikers) {
				strikeClose(fighter, i, enemy);
			} else {
				waitForAPlace(fighter);
			}
		}
		for (Fighter archer : own.support) {
			shoot(archer, enemy);
		}
		for (Fighter craft : own.crafts) {
			fire(craft, enemy);
		}
	}

	private static void waitForAPlace(Fighter fighter) {
		fighter.soldier.attackCooldown = Math.max(0, fighter.soldier.attackCooldown - STEP_TICKS);
	}

	private void strikeClose(Fighter fighter, int index, Line enemy) {
		CombatValues combat = fighter.soldier.combat;
		Fighter target = fighter.rides() && !enemy.support.isEmpty() ? enemy.support.get(index % enemy.support.size())
			: closeTarget(index, enemy, damage(fighter));
		if (battle.gap > CONTACT_GAP || target == null) {
			waitForAPlace(fighter);
			return;
		}
		somebodyCanHit = true;
		Values values = calibration.of(WeaponClass.CLOSE_COMBAT, battle.ground);
		int interval = isCloseWeapon(combat) ? combat.attackInterval()
			: fighter.bayonet.map(WeaponType::interval).orElse(CombatValues.UNARMED.attackInterval());
		int tick = fighter.soldier.attackCooldown;
		for (; tick < STEP_TICKS; tick += interval) {
			if (fighter.dice.chance(values.contact())) {
				add(tick, fighter, target, damage(fighter), values, false);
			}
		}
		fighter.soldier.attackCooldown = tick - STEP_TICKS;
	}

	private boolean isCloseWeapon(CombatValues combat) {
		return catalog.weapon(combat.weaponId()).filter(w -> w.weaponClass() == WeaponClass.CLOSE_COMBAT).isPresent();
	}

	private double damage(Fighter fighter) {
		CombatValues combat = fighter.soldier.combat;
		return (isCloseWeapon(combat) ? combat.attackDamage() : fighter.bayonet.map(WeaponType::damage).orElse(FIST))
			+ combat.extraDamage();
	}

	private Fighter closeTarget(int index, Line enemy, double damage) {
		List<Fighter> soldiers = enemy.front.isEmpty() ? enemy.support : enemy.front;
		if (!soldiers.isEmpty()) {
			return soldiers.get(index % soldiers.size());
		}
		for (Fighter craft : enemy.crafts) {
			if (craft.zone == Zone.FRONT && craft.canBeHurtBy(damage)) {
				return craft;
			}
		}
		return null;
	}

	private void throwAGrenade(Fighter fighter, WeaponType grenade, Line enemy) {
		if (battle.gap <= CONTACT_GAP || Math.floorMod(step * STEP_TICKS + fighter.soldier.id.citizenId() * STEP_TICKS,
				grenade.interval()) >= STEP_TICKS) {
			return;
		}
		Fighter target = shotTarget(fighter, grenade, grenade.damage(), enemy);
		if (target != null) {
			fighter.soldier.ammunition -= grenade.ammunitionPerShot();
			shot(0, fighter, grenade, grenade.damage(), target, enemy);
		}
	}

	private void shoot(Fighter archer, Line enemy) {
		archer.thrown.ifPresent(grenade -> throwAGrenade(archer, grenade, enemy));
		WeaponType weapon = archer.shot.orElseThrow();
		CombatValues combat = archer.soldier.combat;
		double damage = combat.attackDamage() + combat.extraDamage();
		Fighter target = shotTarget(archer, weapon, damage, enemy);
		if (target == null) {
			waitForAPlace(archer);
			return;
		}
		somebodyCanHit = true;
		int tick = archer.soldier.attackCooldown;
		for (; tick < STEP_TICKS; tick += combat.attackInterval()) {
			if (archer.soldier.ammunition < weapon.ammunitionPerShot()) {
				break;
			}
			archer.soldier.ammunition -= weapon.ammunitionPerShot();
			shot(tick, archer, weapon, damage, target, enemy);
			if (Sweep.sweeps(weapon)) {
				target = shotTarget(archer, weapon, damage, enemy);
			}
		}
		archer.soldier.attackCooldown = Math.max(0, tick - STEP_TICKS);
	}

	private void fire(Fighter fighter, Line enemy) {
		for (String weaponId : fighter.craftType.weapons()) {
			Optional<WeaponType> weapon = catalog.weapon(weaponId);
			if (weapon.isPresent() && weapon.get().weaponClass() != WeaponClass.CONTACT
					&& ammunition(fighter.craft, weapon.get()) >= weapon.get().ammunitionPerShot()) {
				fire(fighter, weapon.get(), enemy);
			}
		}
	}

	private void fire(Fighter fighter, WeaponType weapon, Line enemy) {
		Fighter target = shotTarget(fighter, weapon, weapon.damage(), enemy);
		if (target == null) {
			return;
		}
		somebodyCanHit = true;
		long clock = step * STEP_TICKS + fighter.craft.id;
		int interval = weapon.meanInterval();
		for (int tick = (int) Math.floorMod(-clock, (long) interval); tick < STEP_TICKS; tick += interval) {
			if (ammunition(fighter.craft, weapon) < weapon.ammunitionPerShot()) {
				return;
			}
			use(fighter.craft, weapon);
			for (int rocket = 0; rocket < weapon.aim().salvo(); rocket++) {
				shot(tick, fighter, weapon, weapon.damage(), target, enemy);
			}
		}
	}

	private static int ammunition(Craft craft, WeaponType weapon) {
		return weapon.heavy() ? craft.heavyAmmunition : craft.lightAmmunition;
	}

	private static void use(Craft craft, WeaponType weapon) {
		if (weapon.heavy()) {
			craft.heavyAmmunition -= weapon.ammunitionPerShot();
		} else {
			craft.lightAmmunition -= weapon.ammunitionPerShot();
		}
	}

	private Fighter shotTarget(Fighter attacker, WeaponType weapon, double damage, Line enemy) {
		if (attacker.task != null) {
			List<Fighter> wanted = wanted(attacker, weapon, damage, enemy);
			if (!wanted.isEmpty()) {
				return wanted.get(attacker.dice.index(wanted.size()));
			}
		}
		List<Fighter> crafts = enemy.crafts.isEmpty() ? List.of() : craftsInReach(attacker, weapon, damage, enemy);
		if (weapon.aim().atAircraft()) {
			List<Fighter> aircraft = crafts.stream().filter(craft -> craft.zone == Zone.AIR).toList();
			if (!aircraft.isEmpty()) {
				return aircraft.get(attacker.dice.index(aircraft.size()));
			}
		}
		if (weapon.guided()) {
			return crafts.isEmpty() ? null : crafts.get(attacker.dice.index(crafts.size()));
		}
		List<Fighter> soldiers = List.of();
		if (!enemy.front.isEmpty() && reaches(attacker, weapon, Zone.FRONT)) {
			soldiers = enemy.front;
		} else if (reaches(attacker, weapon, Zone.SUPPORT)) {
			soldiers = enemy.support;
		}
		if (!crafts.isEmpty() && (soldiers.isEmpty() || weapon.heavy() || attacker.dice.chance(SHOT_AT_CRAFT))) {
			return crafts.get(attacker.dice.index(crafts.size()));
		}
		return soldiers.isEmpty() ? null : soldiers.get(attacker.dice.index(soldiers.size()));
	}

	private List<Fighter> craftsInReach(Fighter attacker, WeaponType weapon, double damage, Line enemy) {
		if (lastSearch == null || !lastSearch.isFor(attacker, weapon, damage, enemy)) {
			lastSearch = new CraftSearch(attacker.zone, attacker.visits, weapon, damage, enemy, enemy.crafts.stream()
				.filter(craft -> reaches(attacker, weapon, craft.zone) && craft.canBeHurtBy(damage)).toList());
		}
		return lastSearch.found;
	}

	private List<Fighter> wanted(Fighter attacker, WeaponType weapon, double damage, Line enemy) {
		HelpRequest.Target target = attacker.task.target();
		if (target.isACraft()) {
			return enemy.crafts.stream().filter(craft -> craft.squad == attacker.task.enemy()
				&& reaches(attacker, weapon, craft.zone) && craft.canBeHurtBy(damage)).toList();
		}
		if (target != HelpRequest.Target.SOLDIERS) {
			return List.of();
		}
		return Stream.concat(enemy.front.stream(), enemy.support.stream())
			.filter(soldier -> soldier.squad == attacker.task.enemy() && reaches(attacker, weapon, soldier.zone)).toList();
	}

	private boolean reaches(Fighter attacker, WeaponType weapon, Zone zone) {
		boolean isAnAirFight = attacker.visits && attacker.zone == Zone.AIR && zone == Zone.AIR;
		boolean hits = weapon.zones().map(zones -> zones.reach(attacker.zone, zone))
			.orElseGet(() -> calibration.reaches(weapon.weaponClass(), zone));
		return hits && !isAnAirFight && distance(attacker.zone, zone) <= weapon.reach();
	}

	private double distance(Zone own, Zone enemy) {
		return own == Zone.AIR || enemy == Zone.AIR ? AIR_DISTANCE : battle.gap + depth(own) + depth(enemy);
	}

	private static double depth(Zone zone) {
		return switch (zone) {
			case SUPPORT, REAR -> SUPPORT_DEPTH;
			case SEA -> SEA_DEPTH;
			default -> 0;
		};
	}

	private void shot(int tick, Fighter attacker, WeaponType weapon, double damage, Fighter target, Line enemy) {
		Values values = calibration.of(weapon.weaponClass(), battle.ground);
		if (weapon.weaponClass() == WeaponClass.FIREARM) {
			bullets.merge(target.squad, 1, Integer::sum);
		}
		double brainFactor = attacker.squad == null ? 1.0 : Brains.accuracyFactor(Brains.level(state, attacker.squad));
		double chance = Math.min(1.0, values.hitChanceAt(distance(attacker.zone, target.zone), weapon.hitDistances())
			* brainFactor / Suppression.spread(attacker.squad, step * STEP_TICKS));
		if (!attacker.dice.chance(weapon.guided() ? 1 - target.craftType.decoys() : chance)) {
			return;
		}
		boolean burst = weapon.weaponClass() == WeaponClass.FIREARM
			|| weapon.weaponClass() == WeaponClass.MACHINE_GUN;
		add(tick, attacker, target, damage, values, burst);
		if (weapon.heavy() && !target.isCraft()) {
			List<Fighter> near = enemy.targets(target.zone);
			int first = near.indexOf(target);
			int bodies = Math.min(near.size(), (int) Math.round(values.blastCount()));
			for (int i = 1; i < bodies; i++) {
				add(tick, attacker, near.get((first + i) % near.size()), damage, values, false);
			}
		}
	}

	private void add(int tick, Fighter attacker, Fighter target, double damage, Values values, boolean burst) {
		double adjusted = damage;
		if (!target.isCraft() && target.squad != null) {
			int defenderKingdom = Armies.ofSquad(state, target.squad.id).map(a -> a.kingdomId).orElse(0);
			if (defenderKingdom > 0) {
				adjusted *= TrenchLine.damageFactor(state, defenderKingdom, target.soldier.position);
			}
		}
		boolean shieldRaised = !target.isCraft() && target.soldier.combat.shield()
			&& attacker.dice.chance(values.shieldShare());
		strikes.add(new Strike(tick, attacker, target, adjusted, shieldRaised, attacker.dice.roll(), values.gapTicks(), burst));
	}

	private void fight() {
		strikes.sort(Comparator.comparingInt(Strike::tick));
		for (Strike strike : strikes) {
			if (!strike.attacker.aliveAt(strike.tick) || strike.target.diedAt != Fighter.ALIVE) {
				continue;
			}
			if (strike.target.isCraft()) {
				strike.target.takeOnAPart(strike.damage, strike.tick, strike.roll);
				continue;
			}
			HitResult result = strike.burst ? strike.target.takeBullet(strike.damage, strike.tick, strike.shieldRaised) : strike.target.take(new Hit(strike.damage, true, strike.tick), strike.shieldRaised, false);
			if (result.healthLost() > 0) {
				strike.target.lostTicks = strike.gapTicks;
			}
		}
	}

	private void settle(Line own, Line enemy) {
		List<Fighter> all = new ArrayList<>(own.strength());
		own.addAll(all);
		for (Fighter fighter : all) {
			fighter.rest(STEP_TICKS);
			if (fighter.isCraft()) {
				if (fighter.diedAt != Fighter.ALIVE) {
					destroy(fighter);
				}
				continue;
			}
			fighter.soldier.attackCooldown += (int) Math.round(fighter.lostTicks);
			if (fighter.diedAt != Fighter.ALIVE) {
				kill(fighter.soldier);
			}
		}
		double enemiesForEach = (double) enemy.strength() / own.strength();
		for (Squad squad : own.squads) {
			settle(squad, enemiesForEach);
		}
	}

	private void settle(Squad squad, double enemiesForEach) {
		boolean holds = catalog.orderKind(squad.order.type()).filter(kind -> kind == OrderKind.STAY).isPresent();
		Losses.settle(squad, holds, enemiesForEach);
		if (Morale.state(squad.morale) == Morale.State.BROKEN) {
			squad.members.stream().filter(Line::fights).forEach(m -> m.state = SoldierState.BROKEN);
			squad.report = new SquadReport(SquadReport.State.RETREATING, "broken");
		} else {
			squad.report = new SquadReport(SquadReport.State.FIGHTING, "");
		}
	}

	private void kill(Soldier soldier) {
		Losses.die(state, soldier);
		battle.dead.add(soldier.id);
	}

	private void destroy(Fighter fighter) {
		battle.dead.addAll(Wrecks.destroy(state, fighter.craftType, fighter.craft,
			() -> fighter.dice.chance(Wrecks.CREW_LIVES)));
	}
}
