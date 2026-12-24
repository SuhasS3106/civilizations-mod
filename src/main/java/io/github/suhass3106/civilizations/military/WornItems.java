package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.Worn;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

public final class WornItems {
	private WornItems() {
	}

	public static Worn of(UnitType unit) {
		return of(equipment(unit));
	}

	public static Map<EquipmentSlot, ItemStack> equipment(UnitType unit) {
		Map<EquipmentSlot, ItemStack> items = new EnumMap<>(EquipmentSlot.class);
		unit.equipment().forEach((slot, id) -> item(id).ifPresent(item -> items.put(EquipmentSlot.byName(slot), item)));
		return items;
	}

	public static Worn of(Map<EquipmentSlot, ItemStack> items) {
		double armour = 0;
		double toughness = 0;
		double knockbackResistance = 0;
		boolean shield = false;
		for (Map.Entry<EquipmentSlot, ItemStack> worn : items.entrySet()) {
			EquipmentSlot slot = worn.getKey();
			armour += total(worn.getValue(), slot, Attributes.ARMOR);
			toughness += total(worn.getValue(), slot, Attributes.ARMOR_TOUGHNESS);
			knockbackResistance += total(worn.getValue(), slot, Attributes.KNOCKBACK_RESISTANCE);
			shield |= slot == EquipmentSlot.OFFHAND && worn.getValue().has(DataComponents.BLOCKS_ATTACKS);
		}
		return new Worn(armour, toughness, knockbackResistance, shield);
	}

	public static Optional<ItemStack> item(String id) {
		return Optional.ofNullable(Identifier.tryParse(id)).flatMap(BuiltInRegistries.ITEM::getOptional)
			.map(ItemStack::new);
	}

	public static double total(ItemStack item, EquipmentSlot slot, Holder<Attribute> attribute) {
		ItemAttributeModifiers modifiers = item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS,
			ItemAttributeModifiers.EMPTY);
		return modifiers.modifiers().stream()
			.filter(entry -> entry.slot().test(slot) && entry.attribute().is(attribute))
			.mapToDouble(entry -> entry.modifier().amount())
			.sum();
	}
}
