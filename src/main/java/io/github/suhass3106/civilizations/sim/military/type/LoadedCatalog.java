package io.github.suhass3106.civilizations.sim.military.type;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

public final class LoadedCatalog implements MilitaryCatalog {
	public static final LoadedCatalog EMPTY = new LoadedCatalog(List.of(), List.of(), List.of(), List.of(), error -> { });

	private final Map<String, UnitType> units;
	private final Map<String, WeaponType> weapons;
	private final Map<String, OrderType> orders;
	private final Map<String, EraType> eras;

	private final Function<UnitType, Worn> equipment;
	private final Map<String, Worn> worn = new ConcurrentHashMap<>();

	public LoadedCatalog(Collection<UnitType> units, Collection<WeaponType> weapons, Collection<OrderType> orders,
			Collection<EraType> eras, Consumer<String> errors) {
		this(units, weapons, orders, eras, errors, unit -> Worn.NOTHING);
	}

	public LoadedCatalog(Collection<UnitType> units, Collection<WeaponType> weapons, Collection<OrderType> orders,
			Collection<EraType> eras, Consumer<String> errors, Function<UnitType, Worn> equipment) {
		this.equipment = equipment;
		this.weapons = byId(weapons, WeaponType::id);
		this.orders = byId(orders, OrderType::id);
		this.eras = byId(eras, EraType::id);
		this.units = byId(units.stream().filter(unit -> usable(unit, errors)).toList(), UnitType::id);
	}

	private static <T> Map<String, T> byId(Collection<T> types, Function<T, String> id) {
		Map<String, T> map = new TreeMap<>();
		types.forEach(type -> map.put(id.apply(type), type));
		return map;
	}

	private boolean usable(UnitType unit, Consumer<String> errors) {
		List<String> unknownWeapons = unit.weapons().stream().filter(id -> !weapons.containsKey(id)).toList();
		if (!unknownWeapons.isEmpty()) {
			errors.accept("Unit " + unit.id() + " has the unknown weapons " + unknownWeapons + "; skipped");
			return false;
		}
		warnAboutKinds(unit, errors);
		return true;
	}

	private void warnAboutKinds(UnitType unit, Consumer<String> errors) {
		unit.squad().orderSet().stream().filter(id -> !orders.containsKey(id))
			.forEach(id -> errors.accept("Unit " + unit.id() + " has the unknown order " + id));
		if (!eras.containsKey(unit.era())) {
			errors.accept("Unit " + unit.id() + " has the unknown era " + unit.era());
		}
		if (Kinds.BEHAVIOUR.get(unit.ai().behaviour()).isEmpty()) {
			errors.accept("Unit " + unit.id() + " has the unknown behaviour " + unit.ai().behaviour() + "; it holds");
		}
		if (Kinds.MOVEMENT.get(unit.movement().kind()).isEmpty()) {
			errors.accept("Unit " + unit.id() + " has the unknown movement " + unit.movement().kind());
		}
		if (Kinds.BODY.get(unit.body().kind()).isEmpty()) {
			errors.accept("Unit " + unit.id() + " has the unknown body " + unit.body().kind());
		}
	}

	@Override
	public Optional<UnitType> unit(String id) {
		return Optional.ofNullable(units.get(id));
	}

	@Override
	public Optional<WeaponType> weapon(String id) {
		return Optional.ofNullable(weapons.get(id));
	}

	@Override
	public Optional<OrderType> order(String id) {
		return Optional.ofNullable(orders.get(id));
	}

	@Override
	public EraType era(String id) {
		return Optional.ofNullable(eras.get(id))
			.or(() -> eras.values().stream().min(Comparator.comparingInt(EraType::order)))
			.orElse(EraType.UNKNOWN);
	}

	@Override
	public Worn worn(String unitId) {
		UnitType unit = units.get(unitId);
		return unit == null ? Worn.NOTHING : worn.computeIfAbsent(unitId, id -> equipment.apply(unit));
	}

	@Override
	public Collection<UnitType> units() {
		return units.values();
	}

	@Override
	public Collection<WeaponType> weapons() {
		return weapons.values();
	}

	@Override
	public LoadedCatalog with(Map<String, WeaponChange> changes) {
		if (changes == null || changes.isEmpty()) {
			return this;
		}
		List<WeaponType> updated = weapons.values().stream().map(w -> {
			WeaponChange change = changes.get(w.id());
			return change == null ? w : change.applyTo(w);
		}).toList();
		return new LoadedCatalog(units.values(), updated, orders.values(), eras.values(), ignored -> { }, equipment);
	}
}
