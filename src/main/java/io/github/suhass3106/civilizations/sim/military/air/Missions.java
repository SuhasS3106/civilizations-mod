package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.air.Runway.Request;
import io.github.suhass3106.civilizations.sim.military.air.Runway.Use;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftFuel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.MovementProfile;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.news.Radio;
import io.github.suhass3106.civilizations.sim.military.siege.Bombardment;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequests;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Missions {
	public enum Result {
		GIVEN,
		NOT_AN_AIRCRAFT,
		BUSY,
		NO_AIRFIELD,
		NO_PILOT,
		RUNWAY_DAMAGED,
		WRONG_AIRCRAFT,
		NO_WAR,
		NO_AMMUNITION,
		NO_FUEL,
		OUT_OF_RANGE
	}

	public static final String CARRIES = "carries";
	private static final int NO_TOWN = 0;
	public static final double ALARM = 1200;
	static final double SEES = 500;
	static final double GOES_HOME = 0.4;
	private static final double SPARE_FUEL = 1.25;

	private Missions() {
	}

	public static boolean isAircraft(UnitType type) {
		return CraftKind.of(type.movement().kind()).flies();
	}

	public static boolean isFlying(Craft craft) {
		return craft.mission != null && craft.mission.manoeuvre().flies();
	}

	public static Optional<WeaponType> missile(MilitaryCatalog catalog, Craft craft, UnitType type) {
		return type.weapons().stream().flatMap(id -> catalog.weapon(id).stream())
			.filter(weapon -> weapon.guided() && craft.heavyAmmunition >= weapon.ammunitionPerShot()).findFirst();
	}

	private static boolean hovers(UnitType type) {
		return CraftKind.of(type.movement().kind()) == CraftKind.HOVER;
	}

	public static Result give(CivWorldState state, MilitaryCatalog catalog, Craft craft, Kind kind, Village target,
			long tick) {
		return give(state, catalog, craft, kind, Optional.of(target), middle(target), tick);
	}

	static Result strike(CivWorldState state, MilitaryCatalog catalog, Craft craft, Village town, Vec3d aim, long tick) {
		return give(state, catalog, craft, Kind.STRIKE, Optional.of(town), aim, tick);
	}

	public static Result support(CivWorldState state, MilitaryCatalog catalog, Craft craft, Vec3d place, long tick) {
		return give(state, catalog, craft, Kind.SUPPORT, Optional.empty(), place, tick);
	}

	public static Result escort(CivWorldState state, MilitaryCatalog catalog, Craft craft, Vec3d place, long tick) {
		return give(state, catalog, craft, Kind.ESCORT, Optional.empty(), place, tick);
	}

	static boolean supports(Craft craft) {
		return craft.mission != null && craft.mission.kind() == Kind.SUPPORT
			&& (craft.mission.manoeuvre() == Manoeuvre.WAIT || craft.mission.manoeuvre().goesOut());
	}

	static Result drop(CivWorldState state, MilitaryCatalog catalog, Craft craft, Kind kind, Vec3d place, Drop drop,
			long tick) {
		Result result = give(state, catalog, craft, kind, Optional.empty(), place, tick);
		if (result == Result.GIVEN) {
			craft.mission = craft.mission.with(drop);
		}
		return result;
	}

	static Result check(CivWorldState state, MilitaryCatalog catalog, Craft craft, Kind kind, Vec3d place) {
		Optional<UnitType> type = catalog.unit(craft.typeId).filter(Missions::isAircraft);
		if (type.isEmpty()) {
			return Result.NOT_AN_AIRCRAFT;
		}
		if (craft.mission != null || craft.steered || !craft.care.isReady()) {
			return Result.BUSY;
		}
		return Airfield.homeOf(state, craft, type.get()).map(field -> {
			Craft loaded = craft.copy();
			CraftFuel.load(type.get(), loaded, field.village().stockpile.copy());
			CraftStones.load(catalog, loaded, field.village().stockpile.copy());
			return check(state, catalog, loaded, type.get(), kind, field, Optional.empty(), place);
		}).orElse(Result.NO_AIRFIELD);
	}

	private static Result give(CivWorldState state, MilitaryCatalog catalog, Craft craft, Kind kind,
			Optional<Village> target, Vec3d place, long tick) {
		Optional<UnitType> type = catalog.unit(craft.typeId).filter(Missions::isAircraft);
		if (type.isEmpty()) {
			return Result.NOT_AN_AIRCRAFT;
		}
		if (craft.mission != null || craft.steered || !craft.care.isReady()) {
			return Result.BUSY;
		}
		Optional<Airfield> home = Airfield.homeOf(state, craft, type.get());
		if (home.isEmpty()) {
			Optional<Craft> carrier = CarrierDeck.availableCarrier(state, catalog, craft.kingdomId, type.get(),
				craft.motion.position());
			if (carrier.isPresent() && canDo(catalog, type.get(), kind)
					&& (!kind.needsAmmunition() || hasAmmunition(catalog, craft, type.get()))) {
				craft.mission = new Mission(kind, NO_TOWN, target.map(town -> town.id).orElse(NO_TOWN), place,
					Manoeuvre.WAIT, tick, 0);
				return Result.GIVEN;
			}
			return Result.NO_AIRFIELD;
		}
		Airfield field = home.get();
		CraftFuel.load(type.get(), craft, field.village().stockpile);
		CraftStones.load(catalog, craft, field.village().stockpile);
		Result result = check(state, catalog, craft, type.get(), kind, field, target, place);
		if (result == Result.GIVEN) {
			craft.motion = field.place(state, craft);
			craft.mission = new Mission(kind, field.building().id(), target.map(town -> town.id).orElse(NO_TOWN), place, Manoeuvre.WAIT, tick,
				kind.carriesFood() ? load(field.village(), type.get()) : 0);
			if (kind == Kind.STRIKE || kind == Kind.DROP) {
				assignEscort(state, catalog, craft, place, tick);
			}
		}
		return result;
	}

	private static void assignEscort(CivWorldState state, MilitaryCatalog catalog, Craft bomber, Vec3d place, long tick) {
		state.military.crafts.stream()
			.filter(other -> other.id != bomber.id && other.kingdomId == bomber.kingdomId && other.mission == null)
			.filter(other -> catalog.unit(other.typeId).filter(t -> canDo(catalog, t, Kind.ESCORT)).isPresent())
			.findFirst()
			.ifPresent(fighter -> escort(state, catalog, fighter, place, tick));
	}

	private static Result check(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, Kind kind,
			Airfield field, Optional<Village> target, Vec3d place) {
		if (field.isDamaged(state)) {
			return Result.RUNWAY_DAMAGED;
		}
		if (!field.isStaffed()) {
			return Result.NO_PILOT;
		}
		if (!canDo(catalog, type, kind)) {
			return Result.WRONG_AIRCRAFT;
		}
		boolean own = target.flatMap(town -> Kingdoms.of(state, town.id)).filter(owner -> owner.id == craft.kingdomId).isPresent();
		if (kind == Kind.STRIKE ? target.filter(town -> isEnemy(state, craft, town.id)).isEmpty() : kind == Kind.TRANSPORT && !own) {
			return Result.NO_WAR;
		}
		if (kind.needsAmmunition() && !hasAmmunition(catalog, craft, type)) {
			return Result.NO_AMMUNITION;
		}
		double needed = 2 * SPARE_FUEL * Flight.fuelToGetHome(place, field.strip(), type.supply().fuelPerBlock());
		if (type.supply().usesFuel() && needed > type.supply().tank()) {
			return Result.OUT_OF_RANGE;
		}
		return type.supply().usesFuel() && needed > craft.fuel ? Result.NO_FUEL : Result.GIVEN;
	}

	static boolean canDo(MilitaryCatalog catalog, UnitType type, Kind kind) {
		return switch (kind) {
			case PATROL, INTERCEPT, ESCORT -> weapon(catalog, type, true).isPresent()
				&& type.ai().answers().contains(HelpRequest.Target.AIRCRAFT);
			case STRIKE -> weapon(catalog, type, false).isPresent();
			case TRANSPORT, FEED -> type.ai().parameters().containsKey(CARRIES);
			case DROP -> type.ai().parameters().containsKey(AirDrop.SOLDIERS);
			case PICK_UP -> hovers(type) && type.ai().parameters().containsKey(AirDrop.SOLDIERS);
			case LOOK -> type.sightFactor() > 1;
			case SUPPORT -> !type.weapons().isEmpty() && !type.ai().answers().isEmpty();
		};
	}

	private static Optional<WeaponType> weapon(MilitaryCatalog catalog, UnitType type, boolean atAircraft) {
		return type.weapons().stream().flatMap(id -> catalog.weapon(id).stream())
			.filter(weapon -> atAircraft ? weapon.aim().atAircraft()
				: weapon.heavy() && !weapon.guided()).findFirst();
	}

	private static boolean hasAmmunition(MilitaryCatalog catalog, Craft craft, UnitType type) {
		return type.weapons().stream().flatMap(id -> catalog.weapon(id).stream()).anyMatch(weapon ->
			(weapon.heavy() ? craft.heavyAmmunition : craft.lightAmmunition) >= weapon.ammunitionPerShot());
	}

	private static boolean isEnemy(CivWorldState state, Craft craft, int townId) {
		return Kingdoms.of(state, townId).filter(owner -> Wars.atWar(state, craft.kingdomId, owner.id)).isPresent();
	}

	private static long load(Village village, UnitType type) {
		long food = Math.min(village.food, type.ai().parameters().get(CARRIES).longValue());
		village.food -= food;
		return food;
	}

	static Vec3d middle(Village village) {
		return new Vec3d(village.centre.x() + 0.5, village.centre.y(), village.centre.z() + 0.5);
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			if (craft.mission != null) {
				catalog.unit(craft.typeId).ifPresent(type -> step(state, catalog, craft, type, ticks));
			}
		}
	}

	private static void step(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, long ticks) {
		Optional<Airfield> home = Airfield.homeOf(state, craft, type);
		if (home.isEmpty()) {
			if (craft.mission.manoeuvre().flies()) {
				Wrecks.destroy(state, type, craft, () -> true);
			}
			craft.mission = null;
			return;
		}
		Airfield field = home.get();
		if (craft.mission.manoeuvre() == Manoeuvre.WAIT) {
			start(state, craft, type, field);
			return;
		}
		decide(state, catalog, craft, type, field);
		if (!craft.bodied) {
			fly(state, catalog, craft, type, field, ticks);
		}
	}

	private static void start(CivWorldState state, Craft craft, UnitType type, Airfield field) {
		Mission mission = craft.mission;
		if (mission.kind() == Kind.INTERCEPT && raider(state, craft, mission.target()).isEmpty()) {
			return;
		}
		if (mission.kind() == Kind.SUPPORT && battle(state, craft).isEmpty()) {
			return;
		}
		if (mayUseTheRunway(state, craft, type, field)) {
			craft.motion = CraftMotion.at(field.strip().start(), field.strip().yaw());
			craft.mission = mission.now(Manoeuvre.TAKE_OFF);
		}
	}

	private static void decide(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, Airfield field) {
		Mission mission = craft.mission;
		if (!mission.manoeuvre().goesOut()) {
			return;
		}
		boolean lowFuel = type.supply().usesFuel() && craft.fuel <= SPARE_FUEL
			* Flight.fuelToGetHome(craft.motion.position(), field.strip(), type.supply().fuelPerBlock());
		boolean damaged = CraftParts.health(craft, CraftParts.body(type)) < GOES_HOME;
		boolean done = switch (mission.kind()) {
			case PATROL, INTERCEPT, ESCORT -> !hasAmmunition(catalog, craft, type);
			case PICK_UP -> mission.cargo() > 0 || !AirDrop.waits(state, craft);
			case LOOK -> TetherFlight.isTethered(type) ? TetherFlight.comesDown(state, craft)
				: !Radio.reaches(state, craft.kingdomId, craft.motion.position());
			case STRIKE -> !isEnemy(state, craft, mission.townId()) || !hasAmmunition(catalog, craft, type);
			case TRANSPORT, FEED -> mission.cargo() == 0;
			case DROP -> mission.drop().squads().isEmpty();
			case SUPPORT -> !hasAmmunition(catalog, craft, type) || battle(state, craft).isEmpty();
		};
		if (lowFuel || damaged || done) {
			craft.mission = mission.now(Manoeuvre.RETURN);
		} else if (mission.kind().hunts()) {
			hunt(state, craft);
		} else if (mission.kind() == Kind.FEED) {
			AirDrop.placeOfTheArmy(state, mission).ifPresent(place -> craft.mission = mission.to(place));
		} else if (mission.kind() == Kind.SUPPORT) {
			craft.mission = mission.to(HelpRequests.answeredBy(state, craft).map(HelpRequest::place)
				.orElseGet(() -> battle(state, craft).orElseThrow().place));
		}
	}

	private static Optional<Battle> battle(CivWorldState state, Craft craft) {
		return HelpRequests.battleNear(state, craft.kingdomId, craft.mission.target(), ALARM);
	}

	private static Optional<Vec3d> raider(CivWorldState state, Craft craft, Vec3d town) {
		return AirFire.nearestEnemy(state, craft.kingdomId, town, ALARM).map(enemy -> enemy.motion.position())
			.or(() -> Radar.nearestEnemyAircraft(state, craft.kingdomId, town));
	}

	private static void hunt(CivWorldState state, Craft craft) {
		Mission mission = craft.mission;
		Optional<Craft> enemy = AirFire.nearestEnemy(state, craft.kingdomId, craft.motion.position(), SEES);
		Optional<Vec3d> town = Villages.byId(state, mission.townId()).map(Missions::middle);
		if (enemy.isEmpty() && mission.kind() == Kind.INTERCEPT && town.isPresent()) {
			craft.mission = raider(state, craft, town.get()).map(mission::to).orElse(mission.now(Manoeuvre.RETURN));
			return;
		}
		enemy.map(other -> other.motion.position()).or(() -> town).ifPresent(place -> craft.mission = mission.to(place));
	}

	private static void fly(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, Airfield field,
			long ticks) {
		Mission mission = craft.mission;
		if (TetherFlight.isTethered(type)) {
			riseOrSink(state, craft, field);
			return;
		}
		boolean out = mission.manoeuvre().goesOut() || mission.manoeuvre() == Manoeuvre.TAKE_OFF;
		Vec3d at = craft.motion.position();
		if (mission.manoeuvre().usesTheRunway() && !out) {
			comeDown(state, craft, type, field, ticks);
			return;
		}
		Vec3d goal = out ? mission.target() : Flight.lineUp(field.strip());
		Vec3d level = new Vec3d(goal.x(), Math.max(goal.y(), field.strip().start().y()) + cruiseHeight(type), goal.z());
		double way = level.subtract(at).horizontalLength();
		double step = type.movement().speed() * CraftParts.speedFactor(craft) * ticks;
		if (out) {
			boolean near = way <= Flight.ATTACK_FROM;
			double goes = mission.kind().comesDown() ? Math.min(way, step) : Math.max(0, way - Flight.ATTACK_FROM / 2);
			move(craft, at, level, way, near ? goes : step);
			craft.mission = mission.now(Manoeuvre.CRUISE);
			if (near) {
				pass(state, catalog, craft, type);
			}
		} else if (way > step) {
			move(craft, at, level, way, step);
			craft.mission = mission.now(Manoeuvre.RETURN);
		} else if (mayUseTheRunway(state, craft, type, field)) {
			move(craft, at, level, way, way);
			craft.mission = mission.now(Manoeuvre.APPROACH);
		}
	}

	private static void riseOrSink(CivWorldState state, Craft craft, Airfield field) {
		if (craft.mission.manoeuvre().goesOut() || craft.mission.manoeuvre() == Manoeuvre.TAKE_OFF) {
			craft.motion = CraftMotion.at(field.strip().start().add(new Vec3d(0, TetherMovement.ROPE, 0)), craft.motion.yaw());
			craft.mission = craft.mission.now(Manoeuvre.CRUISE);
		} else {
			finish(state, craft, field);
		}
	}

	private static void comeDown(CivWorldState state, Craft craft, UnitType type, Airfield field, long ticks) {
		Vec3d at = craft.motion.position();
		double step = (hovers(type) ? type.movement().speed() : type.movement().minimumSpeed()) * ticks;
		double way = field.strip().start().subtract(at).horizontalLength();
		boolean isOverTheRunway = field.strip().along(at) > 0;
		if (way <= step || isOverTheRunway) {
			finish(state, craft, field);
			return;
		}
		move(craft, at, field.strip().start(), way, step);
		craft.motion = Flight.onTheGlide(craft.motion, field.strip());
		craft.mission = craft.mission.now(Manoeuvre.APPROACH);
	}

	private static void move(Craft craft, Vec3d at, Vec3d goal, double way, double step) {
		double part = way == 0 ? 0 : Math.min(1, step / way);
		Vec3d place = at.lerp(goal, part);
		double yaw = way == 0 ? craft.motion.yaw()
			: Math.toDegrees(Math.atan2(at.x() - goal.x(), goal.z() - at.z()));
		craft.motion = new CraftMotion(new Vec3d(place.x(), goal.y(), place.z()), yaw, 0, 0, craft.motion.speed());
	}

	public static double cruiseHeight(UnitType type) {
		if (TetherFlight.isTethered(type)) {
			return TetherMovement.ROPE;
		}
		return hovers(type) ? HoverFlight.CRUISE_HEIGHT : Flight.CRUISE_HEIGHT;
	}

	public static boolean falls(Craft craft, UnitType type) {
		return hovers(type) && craft.mission != null && craft.mission.manoeuvre().flies()
			&& type.parts().containsKey(CraftParts.ENGINE) && CraftParts.health(craft, CraftParts.ENGINE) <= 0;
	}

	public static void landHere(CivWorldState state, Craft craft, UnitType type, Vec3d ground) {
		AirDrop.getOff(state, craft, ground);
		craft.mission = null;
		craft.motion = CraftMotion.at(ground, craft.motion.yaw());
	}

	static void fallFrom(CivWorldState state, Craft craft, UnitType type) {
		landHere(state, craft, type, craft.motion.position().subtract(new Vec3d(0, cruiseHeight(type), 0)));
	}

	public static CraftControl steer(Craft craft, UnitType type, Airfield field, MovementProfile profile,
			MotionGround ground) {
		if (falls(craft, type)) {
			return HoverFlight.fall(craft.motion);
		}
		if (TetherFlight.isTethered(type)) {
			return TetherFlight.steer(craft.mission.manoeuvre(), craft.motion);
		}
		return hovers(type) ? HoverFlight.steer(craft.mission, craft.motion, field.strip(), ground)
			: Flight.steer(craft.mission.manoeuvre(), craft.motion, craft.mission.target(), field.strip(), profile, ground);
	}

	public static void finish(CivWorldState state, Craft craft, Airfield field) {
		AirDrop.getOff(state, craft, field.strip().start());
		craft.mission = null;
		craft.motion = field.place(state, craft);
	}

	public static Optional<WeaponType> bomb(MilitaryCatalog catalog, Craft craft, UnitType type) {
		return weapon(catalog, type, false).filter(bomb -> craft.heavyAmmunition >= bomb.ammunitionPerShot());
	}

	private static void pass(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type) {
		Optional<Village> town = Villages.byId(state, craft.mission.townId());
		if (craft.mission.kind().carriesFood()) {
			deliver(state, catalog, craft);
		} else if (craft.mission.kind() == Kind.DROP) {
			AirDrop.release(state, craft);
		} else if (craft.mission.kind().comesDown()) {
			AirDrop.board(state, craft);
		} else if (craft.mission.kind() == Kind.STRIKE && isEnemy(state, craft, craft.mission.townId())) {
			bomb(catalog, craft, type).ifPresent(bomb -> {
				craft.heavyAmmunition -= bomb.ammunitionPerShot();
				town.flatMap(village -> Bombardment.nearest(state, village, craft.mission.target()))
					.ifPresent(building -> StructureHealth.damage(state,
						StructureId.building(town.get().id, building.id()),
						Bombardment.damage(bomb.blast().orElseThrow())));
			});
		}
	}

	public static void deliver(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		if (craft.mission.kind() == Kind.FEED) {
			AirDrop.deliver(state, catalog, craft);
			return;
		}
		Villages.byId(state, craft.mission.townId()).ifPresent(village -> village.food += craft.mission.cargo());
		craft.mission = craft.mission.unloaded();
	}

	public static Manoeuvre next(CivWorldState state, Craft craft, UnitType type, Airfield field, MotionGround ground) {
		Manoeuvre now = craft.mission.manoeuvre();
		if (TetherFlight.isTethered(type)) {
			return TetherFlight.next(now, craft.motion, ground);
		}
		Manoeuvre next = hovers(type) ? HoverFlight.next(craft.mission, craft.motion, field.strip(), ground)
			: Flight.next(now, craft.motion, craft.mission.target(), field.strip(), ground);
		boolean joins = next == Manoeuvre.APPROACH && now == Manoeuvre.RETURN;
		return joins && !mayUseTheRunway(state, craft, type, field) ? now : next;
	}

	private static boolean mayUseTheRunway(CivWorldState state, Craft craft, UnitType type, Airfield field) {
		List<Craft> users = state.military.crafts.stream()
			.filter(other -> other.mission != null && other.mission.airfieldId() == field.building().id()
				&& Objects.equals(other.homeVillageId, field.village().id)).toList();
		if (users.stream().anyMatch(other -> other != craft && other.mission.manoeuvre().usesTheRunway())) {
			return false;
		}
		List<Request> waiting = users.stream()
			.filter(other -> other == craft || other.mission.manoeuvre() == Manoeuvre.RETURN && isNear(other, field))
			.map(other -> new Request(other.id, other.mission.manoeuvre() == Manoeuvre.WAIT ? Use.TAKE_OFF : Use.LAND,
				CraftFuel.range(type, other), other.mission.since())).toList();
		boolean blocked = field.isDamaged(state) && craft.mission.manoeuvre() == Manoeuvre.WAIT;
		return Runway.next(waiting, blocked).filter(first -> first.craftId() == craft.id).isPresent();
	}

	private static boolean isNear(Craft craft, Airfield field) {
		return craft.motion.position().subtract(field.strip().start()).horizontalLength() <= SEES;
	}
}
