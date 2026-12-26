package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftLife;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Set;

final class AirScene {
	static final MilitaryCatalog CATALOG = TestCatalogs.real();
	static final int FIELD = 7;
	private static final int STEP = 20;

	final ArmyScene scene = new ArmyScene();
	final CivWorldState state = scene.state;
	final Kingdom own = scene.kingdom("Own", 30);
	final Kingdom enemy = scene.kingdom("Enemy", 30);
	final Village home = scene.capital(own);
	final Village target = scene.capital(enemy);
	long tick;

	AirScene(RunwayPlan plan) {
		field(home, plan);
		field(target, plan);
		Wars.declare(state, own, enemy, "test", 0);
	}

	private static void field(Village village, RunwayPlan plan) {
		build(village, FIELD, "civilizations:house", Effects.NONE.with(Works.airfield(plan)));
		Citizen pilot = village.citizens.getLast();
		pilot.job = Job.STAFF;
		pilot.workplaceId = FIELD;
		village.stockpile = new Stockpile(100_000);
		village.stockpile.add(Goods.FUEL, 1000);
		village.stockpile.add(Goods.LIGHT_AMMUNITION, 1000);
		village.stockpile.add(Goods.HEAVY_AMMUNITION, 1000);
		village.food = 500;
	}

	static void build(Village village, int id, String definition, Effects effects) {
		Pos origin = new Pos(village.centre.x() + id, 64, 20);
		village.buildings.add(new Building(id, definition, 1, origin, 0, Set.of(origin), 0, 0));
		village.buildingEffects.put(id, effects);
	}

	Craft craft(Kingdom kingdom, String type) {
		Craft craft = new Craft(state.military.newId(), type, type, kingdom.id, CraftMotion.at(new Vec3d(1, 64, 1), 0));
		craft.homeVillageId = kingdom.capitalId;
		state.military.crafts.add(craft);
		return craft;
	}

	Craft inTheAir(Kingdom kingdom, String type, Vec3d place) {
		Craft craft = craft(kingdom, type);
		craft.motion = CraftMotion.at(place, 0);
		craft.mission = new Mission(Kind.PATROL, FIELD, kingdom.capitalId, place, Manoeuvre.CRUISE, 0, 0);
		return craft;
	}

	Missions.Result give(Craft craft, Kind kind) {
		return Missions.give(state, CATALOG, craft, kind, kind == Kind.STRIKE ? target : home, tick);
	}

	void fire() {
		tick += STEP;
		AirFire.step(state, CATALOG, tick, STEP);
	}

	void step() {
		tick += STEP;
		state.lastTick = tick;
		CraftLife.step(state, CATALOG, STEP);
		Missions.step(state, CATALOG, STEP);
		AirDrop.step(state, tick, STEP);
	}
}
