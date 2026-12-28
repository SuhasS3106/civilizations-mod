package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.CraftStones;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class ShipBase implements AirBase {
	private static final double MIN_HULL_HEALTH = 0.3;

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Craft ship;
	private final UnitType shipType;
	private final FlightDeck deck;

	public ShipBase(CivWorldState state, MilitaryCatalog catalog, Craft ship, UnitType shipType) {
		this.state = state;
		this.catalog = catalog;
		this.ship = ship;
		this.shipType = shipType;
		this.deck = shipType.body().deck().orElse(new FlightDeck(shipType.body().height(),
			shipType.body().width(), 0, 0, List.of()));
	}

	public static Optional<ShipBase> of(CivWorldState state, MilitaryCatalog catalog, int shipId, int kingdomId,
			UnitType airType) {
		return state.military.crafts.stream()
			.filter(other -> other.id == shipId && other.kingdomId == kingdomId)
			.findFirst()
			.flatMap(carrier -> catalog.unit(carrier.typeId)
				.filter(shipType -> CarrierDeck.canHost(shipType, airType))
				.map(shipType -> new ShipBase(state, catalog, carrier, shipType)));
	}

	public static Optional<ShipBase> deckUnder(CivWorldState state, MilitaryCatalog catalog, Craft aircraft,
			UnitType airType) {
		return state.military.crafts.stream()
			.filter(ship -> ship.id != aircraft.id && ship.kingdomId == aircraft.kingdomId)
			.filter(ship -> catalog.unit(ship.typeId).filter(shipType -> CarrierDeck.canHost(shipType, airType)).isPresent())
			.filter(ship -> CarrierDeck.hostedOn(state, catalog, ship).contains(aircraft))
			.findFirst()
			.flatMap(ship -> catalog.unit(ship.typeId).map(shipType -> new ShipBase(state, catalog, ship, shipType)));
	}

	public Craft ship() {
		return ship;
	}

	@Override
	public int id() {
		return ship.id;
	}

	@Override
	public boolean isShip() {
		return true;
	}

	@Override
	public Optional<Integer> shipId() {
		return Optional.of(ship.id);
	}

	@Override
	public Strip strip() {
		double half = shipType.body().length() / 2.0;
		Vec3d rear = new DeckSpot(-half, 0).world(ship.motion.position(), ship.motion.yaw(), deck.height());
		Vec3d front = new DeckSpot(half, 0).world(ship.motion.position(), ship.motion.yaw(), deck.height());
		return new Strip(rear, front);
	}

	@Override
	public CraftMotion place(Craft craft) {
		if (craft.deckPlace != null) {
			Vec3d pos = craft.deckPlace.world(ship.motion.position(), ship.motion.yaw(), deck.height());
			return CraftMotion.at(pos, ship.motion.yaw());
		}
		Hangar hangar = Hangar.of(state, catalog, ship);
		hangar.store(craft);
		return craft.motion;
	}

	@Override
	public Vec3d start() {
		double half = shipType.body().length() / 2.0;
		double catapultAlong = deck.catapult() > 0 ? half - deck.catapult() / 2.0 : 0;
		return new DeckSpot(catapultAlong, 0).world(ship.motion.position(), ship.motion.yaw(), deck.height());
	}

	@Override
	public Vec3d approach() {
		return Flight.lineUp(strip());
	}

	@Override
	public double yaw() {
		return ship.motion.yaw();
	}

	@Override
	public boolean isDamaged(CivWorldState worldState) {
		return !ship.care.isReady() || CraftParts.health(ship, CraftParts.body(shipType)) < MIN_HULL_HEALTH;
	}

	@Override
	public boolean isStaffed() {
		return !ship.crew.isEmpty();
	}

	@Override
	public boolean supply(CivWorldState worldState, Craft craft, UnitType type) {
		boolean supplied = false;
		if (type.supply().usesFuel()) {
			double needed = Math.max(0, type.supply().tank() - craft.fuel);
			double give = Math.min(needed, ship.fuel);
			if (give > 0) {
				ship.fuel -= give;
				craft.fuel += give;
				supplied = true;
			}
		}
		boolean usesHeavy = type.weapons().stream().flatMap(id -> catalog.weapon(id).stream())
			.anyMatch(w -> w.heavy() && !w.ammunition().equals(WeaponType.NO_AMMUNITION));
		if (usesHeavy) {
			int needed = Math.max(0, (int) type.supply().ammunitionPerDay() - craft.heavyAmmunition);
			int give = Math.min(needed, ship.heavyAmmunition);
			if (give > 0) {
				ship.heavyAmmunition -= give;
				craft.heavyAmmunition += give;
				supplied = true;
			}
		}
		int lightTarget = type.ai().parameters().getOrDefault(CraftStones.LIGHT_ROUNDS, 0.0).intValue();
		int lightNeeded = Math.max(0, lightTarget - craft.lightAmmunition);
		int lightGive = Math.min(lightNeeded, ship.lightAmmunition);
		if (lightGive > 0) {
			ship.lightAmmunition -= lightGive;
			craft.lightAmmunition += lightGive;
			supplied = true;
		}
		return supplied;
	}

	@Override
	public void prepareTakeoff(CivWorldState worldState, MilitaryCatalog militaryCatalog, Craft craft) {
		craft.homeShipId = ship.id;
		craft.homeVillageId = null;
		if (craft.stowed) {
			Hangar.of(worldState, militaryCatalog, ship).bringUp(craft.id);
		}
		craft.stowed = false;
	}

	@Override
	public void takeOff(Craft craft) {
		craft.deckPlace = null;
		craft.stowed = false;
	}

	@Override
	public void finishLanding(CivWorldState worldState, MilitaryCatalog militaryCatalog, Craft craft) {
		Hangar hangar = Hangar.of(worldState, militaryCatalog, ship);
		if (!hangar.store(craft)) {
			craft.homeShipId = null;
			craft.deckPlace = null;
			craft.stowed = false;
			catalog.unit(craft.typeId)
				.flatMap(airType -> Airfield.nearest(worldState, craft, airType))
				.ifPresent(field -> {
					craft.homeVillageId = field.village().id;
					craft.motion = field.place(worldState, craft);
				});
		}
	}
}
