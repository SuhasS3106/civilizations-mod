package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Hangar {
	private static final double LEGACY_RADIUS = 12.0;

	private final CivWorldState state;
	private final MilitaryCatalog catalog;
	private final Craft ship;
	private final UnitType shipType;
	private final FlightDeck deck;

	private Hangar(CivWorldState state, MilitaryCatalog catalog, Craft ship, UnitType shipType, FlightDeck deck) {
		this.state = state;
		this.catalog = catalog;
		this.ship = ship;
		this.shipType = shipType;
		this.deck = deck;
	}

	public static Hangar of(CivWorldState state, MilitaryCatalog catalog, Craft ship) {
		UnitType shipType = catalog.unit(ship.typeId).orElseThrow();
		FlightDeck deck = shipType.body().deck().orElse(new FlightDeck(shipType.body().height(),
			shipType.body().width(), 0, 0, List.of()));
		return new Hangar(state, catalog, ship, shipType, deck);
	}

	public int capacity() {
		return CarrierDeck.aircraftCapacity(shipType) + CarrierDeck.helicopterCapacity(shipType);
	}

	public List<Craft> hosted() {
		List<Craft> result = new ArrayList<>();
		for (Craft other : state.military.crafts) {
			if (other.id == ship.id || other.kingdomId != ship.kingdomId) {
				continue;
			}
			if (Objects.equals(other.homeShipId, ship.id)) {
				result.add(other);
			}
		}
		return result;
	}

	public boolean hasRoom(UnitType airType) {
		if (!CarrierDeck.canHost(shipType, airType)) {
			return false;
		}
		boolean heli = isHelicopter(airType);
		int heliCap = CarrierDeck.helicopterCapacity(shipType);
		int planeCap = CarrierDeck.aircraftCapacity(shipType);
		int heliCount = 0;
		int planeCount = 0;
		for (Craft craft : hosted()) {
			UnitType type = catalog.unit(craft.typeId).orElse(null);
			if (type == null) {
				continue;
			}
			if (isHelicopter(type) && heliCap > 0) {
				heliCount++;
			} else {
				planeCount++;
			}
		}
		if (heli && heliCap > 0) {
			return heliCount < heliCap;
		}
		return planeCount < planeCap;
	}

	public boolean store(Craft aircraft) {
		if (Objects.equals(aircraft.homeShipId, ship.id)) {
			if (aircraft.deckPlace == null && !aircraft.stowed) {
				placeOnDeckOrStow(aircraft);
			}
			return true;
		}
		UnitType airType = catalog.unit(aircraft.typeId).orElse(null);
		if (airType == null || !hasRoom(airType)) {
			return false;
		}
		aircraft.homeShipId = ship.id;
		aircraft.homeVillageId = null;
		placeOnDeckOrStow(aircraft);
		return true;
	}

	public Optional<DeckSpot> bringUp(int craftId) {
		Craft target = null;
		for (Craft craft : hosted()) {
			if (craft.id == craftId) {
				target = craft;
				break;
			}
		}
		if (target == null) {
			return Optional.empty();
		}
		if (!target.stowed && target.deckPlace != null) {
			return Optional.of(target.deckPlace);
		}
		Optional<DeckSpot> free = freeDeckSpot();
		if (free.isEmpty()) {
			for (Craft other : hosted()) {
				if (other.id != craftId && !other.stowed && other.deckPlace != null
						&& !other.steered && other.mission == null) {
					DeckSpot freed = other.deckPlace;
					stow(other);
					free = Optional.of(freed);
					break;
				}
			}
		}
		if (free.isEmpty()) {
			return Optional.empty();
		}
		DeckSpot spot = free.get();
		target.stowed = false;
		target.deckPlace = spot;
		target.motion = worldMotion(spot);
		return Optional.of(spot);
	}

	public void sort() {
		Vec3d shipPos = ship.motion.position();
		for (Craft other : state.military.crafts) {
			if (other.id == ship.id || other.kingdomId != ship.kingdomId || other.mission != null || other.steered) {
				continue;
			}
			if (other.homeShipId != null && !Objects.equals(other.homeShipId, ship.id)) {
				continue;
			}
			UnitType airType = catalog.unit(other.typeId).orElse(null);
			if (airType == null || !CarrierDeck.canHost(shipType, airType)) {
				continue;
			}
			if (Objects.equals(other.homeShipId, ship.id)) {
				if (other.stowed) {
					other.motion = CraftMotion.at(shipPos, ship.motion.yaw());
				} else if (other.deckPlace == null) {
					placeOnDeckOrStow(other);
				}
				continue;
			}
			DeckSpot local = DeckSpot.at(other.motion.position(), shipPos, ship.motion.yaw());
			boolean near = deck.contains(local, shipType.body().length())
				|| other.motion.position().subtract(shipPos).horizontalLength() <= LEGACY_RADIUS;
			if (near) {
				store(other);
			}
		}
	}

	private void placeOnDeckOrStow(Craft aircraft) {
		Optional<DeckSpot> free = freeDeckSpot();
		if (free.isPresent()) {
			aircraft.stowed = false;
			aircraft.deckPlace = free.get();
			aircraft.motion = worldMotion(free.get());
		} else {
			stow(aircraft);
		}
	}

	private void stow(Craft aircraft) {
		aircraft.stowed = true;
		aircraft.deckPlace = null;
		aircraft.motion = CraftMotion.at(ship.motion.position(), ship.motion.yaw());
	}

	private Optional<DeckSpot> freeDeckSpot() {
		for (DeckSpot spot : deck.places()) {
			boolean taken = hosted().stream()
				.anyMatch(c -> !c.stowed && spot.equals(c.deckPlace));
			if (!taken) {
				return Optional.of(spot);
			}
		}
		return Optional.empty();
	}

	private CraftMotion worldMotion(DeckSpot spot) {
		Vec3d world = spot.world(ship.motion.position(), ship.motion.yaw(), deck.height());
		return CraftMotion.at(world, ship.motion.yaw());
	}

	private static boolean isHelicopter(UnitType type) {
		return "hover".equals(type.movement().kind());
	}
}
