package io.github.suhass3106.civilizations.sim.military.battle;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.CalibrationCodec;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class BattleScene {
	static final String SWORDSMAN = "civilizations:swordsman";
	static final String ARCHER = "civilizations:archer";
	static final String ATTACK = "attack";
	private static final int SQUAD = 12;
	private static final Path CALIBRATION =
		Path.of("src/main/resources/data/civilizations/civ_calibration/default.json");
	private static final MilitaryCatalog CATALOG = TestCatalogs.withTestPack(error -> { });
	public static final BattleRules RULES = new BattleRules(CATALOG, calibration());

	final ArmyScene scene;
	final CivWorldState state;

	BattleScene() {
		this(new ArmyScene());
	}

	public BattleScene(ArmyScene scene) {
		this.scene = scene;
		this.state = scene.state;
	}

	private static Calibration calibration() {
		try {
			return new Calibration(CalibrationCodec.CALIBRATION.parse(JsonOps.INSTANCE,
				JsonParser.parseString(Files.readString(CALIBRATION))).getOrThrow(), message -> { });
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	Army army(Kingdom kingdom, String unit, int soldiers) {
		Army army = Armies.create(state, kingdom.id, "Army");
		add(army, unit, soldiers);
		return army;
	}

	Army army(String kingdom, String unit, int soldiers) {
		return army(scene.kingdom(kingdom, soldiers + 30), unit, soldiers);
	}

	void add(Army army, String unit, int soldiers) {
		Village home = state.villages.stream()
			.filter(v -> state.kingdoms.stream().anyMatch(k -> k.id == army.kingdomId && k.villageIds.contains(v.id)))
			.findFirst().orElseThrow();
		int left = soldiers;
		while (left > 0) {
			Squad squad = Armies.addSquad(state, army, unit, ArmyScene.PLACE);
			squad.order = Order.of(ATTACK, new OrderTarget.Place(ArmyScene.PLACE), Order.Giver.NOBODY, 0);
			int members = Math.min(SQUAD, left);
			for (Citizen citizen : home.citizens.stream().filter(Citizen::civilianAdult).limit(members).toList()) {
				Soldier soldier = Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), unit).orElseThrow();
				soldier.position = ArmyScene.PLACE;
				soldier.ammunition = 32;
			}
			left -= members;
		}
	}

	public Squad craft(Army army, String unitId, int ammunition) {
		UnitType unit = CATALOG.unit(unitId).orElseThrow();
		int crew = unit.crew().minimum();
		add(army, unitId, crew);
		Squad squad = army.squads.getLast();
		Craft craft = new Craft(state.military.newId(), unitId, unitId, army.kingdomId, CraftMotion.at(ArmyScene.PLACE, 0));
		for (int i = 0; i < crew; i++) {
			craft.crew.put(unit.crew().seats().get(i), squad.members.get(i).id);
		}
		craft.heavyAmmunition = ammunition;
		craft.lightAmmunition = ammunition;
		state.military.crafts.add(craft);
		squad.crafts.add(craft.id);
		return squad;
	}

	void order(Army army, String type) {
		army.squads.forEach(squad -> squad.order = Order.of(type, new OrderTarget.Place(ArmyScene.PLACE),
			Order.Giver.NOBODY, 0));
	}

	static List<Soldier> soldiers(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
	}

	void armour(Army army, double armour, boolean shield) {
		soldiers(army).forEach(soldier -> {
			CombatValues plain = CATALOG.combat(soldier.unitId);
			soldier.combat = new CombatValues(plain.maxHealth(), plain.attackDamage(), plain.attackInterval(), plain.reach(),
				plain.weaponId(), armour, 0, 0, 0, 0, shield);
		});
	}

	Battle battle(Army first, Army second, long step) {
		return Battles.start(state, RULES, first, second, ArmyScene.PLACE, step);
	}

	BattleReport finish(Battle battle, int mostSteps) {
		for (int i = 0; i < mostSteps; i++) {
			List<BattleReport> reports = Battles.advance(state, RULES, battle.doneStep + 1);
			if (!reports.isEmpty()) {
				return reports.getFirst();
			}
		}
		throw new AssertionError("the battle did not end in " + mostSteps + " steps");
	}
}
