package io.github.suhass3106.civilizations.sim.military.type;

import io.github.suhass3106.civilizations.sim.military.CombatValues;
import java.util.Collection;
import java.util.Optional;

public interface MilitaryCatalog {
	Optional<UnitType> unit(String id);

	Optional<WeaponType> weapon(String id);

	Optional<OrderType> order(String id);

	EraType era(String id);

	Collection<UnitType> units();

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
