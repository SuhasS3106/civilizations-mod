package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface MilitaryCatalog {
	Optional<UnitType> unit(String id);

	Optional<WeaponType> weapon(String id);

	Optional<OrderType> order(String id);

	EraType era(String id);

	Collection<UnitType> units();

	default Collection<WeaponType> weapons() {
		return List.of();
	}

	default MilitaryCatalog with(Map<String, WeaponChange> changes) {
		if (changes == null || changes.isEmpty()) {
			return this;
		}
		MilitaryCatalog base = this;
		return new MilitaryCatalog() {
			@Override
			public Optional<UnitType> unit(String id) {
				return base.unit(id);
			}

			@Override
			public Optional<WeaponType> weapon(String id) {
				return base.weapon(id).map(w -> {
					WeaponChange change = changes.get(id);
					return change == null ? w : change.applyTo(w);
				});
			}

			@Override
			public Optional<OrderType> order(String id) {
				return base.order(id);
			}

			@Override
			public EraType era(String id) {
				return base.era(id);
			}

			@Override
			public Collection<UnitType> units() {
				return base.units();
			}

			@Override
			public Collection<WeaponType> weapons() {
				return base.weapons().stream().map(w -> {
					WeaponChange change = changes.get(w.id());
					return change == null ? w : change.applyTo(w);
				}).toList();
			}

			@Override
			public Worn worn(String unitId) {
				return base.worn(unitId);
			}
		};
	}

	default Worn worn(String unitId) {
		return Worn.NOTHING;
	}

	default Behaviour behaviour(String unitId) {
		return unit(unitId).flatMap(u -> Kinds.BEHAVIOUR.get(u.ai().behaviour())).orElse(Behaviour.HOLDS);
	}

	default Optional<OrderKind> orderKind(String orderId) {
		return order(orderId).flatMap(order -> Kinds.ORDER.get(order.kind()));
	}

	default CombatValues combat(String unitId) {
		Optional<UnitType> unit = unit(unitId);
		Optional<WeaponType> weapon = unit.filter(u -> !u.isCraft()).flatMap(u -> u.weapons().stream().findFirst())
			.flatMap(this::weapon);
		double health = unit.map(UnitType::health).orElse(CombatValues.UNARMED.maxHealth());
		Worn worn = worn(unitId);
		return weapon.map(w -> new CombatValues(health, w.damage(), w.meanInterval(), w.reach(), w.id(), worn.armour(),
				worn.toughness(), worn.knockbackResistance(), 0, 0, worn.shield()))
			.orElseGet(() -> new CombatValues(health, CombatValues.UNARMED.attackDamage(),
				CombatValues.UNARMED.attackInterval(), CombatValues.UNARMED.reach(), "", worn.armour(),
				worn.toughness(), worn.knockbackResistance(), 0, 0, worn.shield()));
	}
}
