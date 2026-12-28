package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftFuel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public record Airfield(Village village, Building building, Strip strip, List<Vec3d> places, boolean rope)
		implements AirBase {
	public static Stream<Airfield> in(Village village) {
		return village.buildings.stream().flatMap(building -> village.buildingEffects
			.getOrDefault(building.id(), Effects.NONE).works().runway().stream()
			.map(plan -> of(village, building, plan)));
	}

	public static Optional<Airfield> homeOf(CivWorldState state, Craft craft, UnitType type) {
		return Optional.ofNullable(craft.homeVillageId).flatMap(id -> Villages.byId(state, id))
			.flatMap(village -> in(village).filter(field -> field.holds(type))
				.filter(field -> craft.mission == null || craft.mission.airfieldId() == field.building.id())
				.min(Comparator.comparingDouble(field -> field.strip.length())));
	}

	static Optional<Airfield> nearest(CivWorldState state, Craft craft, UnitType type) {
		return Kingdoms.byId(state, craft.kingdomId).stream().flatMap(kingdom -> kingdom.villageIds.stream())
			.flatMap(id -> Villages.byId(state, id).stream()).flatMap(Airfield::in).filter(field -> field.holds(type))
			.min(Comparator.comparingDouble(field ->
				field.strip.start().subtract(craft.motion.position()).horizontalLength()));
	}

	boolean holds(UnitType type) {
		if (rope || TetherFlight.isTethered(type)) {
			return rope && TetherFlight.isTethered(type);
		}
		if (CraftKind.of(type.movement().kind()) == CraftKind.HOVER) {
			return true;
		}
		CraftShape.Take take = CraftShape.Take.of(type.movement());
		double leaves = take.slowest() * Flight.SAFE_SPEED;
		return leaves * leaves / (2 * take.acceleration()) <= strip.length();
	}

	@Override
	public int id() {
		return building.id();
	}

	@Override
	public boolean isShip() {
		return false;
	}

	@Override
	public Optional<Integer> shipId() {
		return Optional.empty();
	}

	@Override
	public Vec3d start() {
		return strip.start();
	}

	@Override
	public Vec3d approach() {
		return Flight.lineUp(strip);
	}

	@Override
	public double yaw() {
		return strip.yaw();
	}

	@Override
	public boolean isDamaged(CivWorldState state) {
		return StructureHealth.stage(state, StructureId.building(village.id, building.id())) != Stage.WHOLE;
	}

	@Override
	public boolean isStaffed() {
		return Staffing.working(village, building.id()) > 0;
	}

	@Override
	public CraftMotion place(Craft craft) {
		return CraftMotion.at(places.get(Math.floorMod(craft.id, places.size())), strip.yaw());
	}

	@Override
	public CraftMotion place(CivWorldState state, Craft craft) {
		int index = (int) state.military.crafts.stream()
			.filter(other -> other.id < craft.id && Objects.equals(other.homeVillageId, village.id))
			.filter(other -> other.typeId.equals(craft.typeId) || other.mission != null).count();
		return CraftMotion.at(places.get(index % places.size()), strip.yaw());
	}

	@Override
	public boolean supply(CivWorldState state, Craft craft, UnitType type) {
		double before = craft.fuel;
		CraftFuel.load(type, craft, village.stockpile);
		return craft.fuel > before;
	}

	@Override
	public boolean supply(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type) {
		double beforeFuel = craft.fuel;
		int beforeLight = craft.lightAmmunition;
		int beforeHeavy = craft.heavyAmmunition;
		CraftFuel.load(type, craft, village.stockpile);
		CraftStones.load(catalog, craft, village.stockpile);
		return craft.fuel > beforeFuel || craft.lightAmmunition > beforeLight || craft.heavyAmmunition > beforeHeavy;
	}

	@Override
	public boolean matches(Craft craft) {
		return craft.mission != null && craft.mission.shipId().isEmpty()
			&& craft.mission.airfieldId() == building.id()
			&& Objects.equals(craft.homeVillageId, village.id);
	}

	@Override
	public long loadFood(UnitType type) {
		long food = Math.min(village.food, type.ai().parameters().get(Missions.CARRIES).longValue());
		village.food -= food;
		return food;
	}

	private static Airfield of(Village village, Building building, RunwayPlan plan) {
		return new Airfield(village, building, new Strip(world(building, plan.start()), world(building, plan.end())),
			plan.places().stream().map(place -> world(building, place)).toList(), plan.rope());
	}

	private static Vec3d world(Building building, Vec3d place) {
		double x = switch (Math.floorMod(building.rotation(), 4)) {
			case 1 -> -place.z();
			case 2 -> -place.x();
			case 3 -> place.z();
			default -> place.x();
		};
		double z = switch (Math.floorMod(building.rotation(), 4)) {
			case 1 -> place.x();
			case 2 -> -place.z();
			case 3 -> -place.x();
			default -> place.z();
		};
		return new Vec3d(building.origin().x() + x + 0.5, building.origin().y() + place.y(),
			building.origin().z() + z + 0.5);
	}
}
