package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.WornItems;
import io.github.suhass3106.civilizations.sim.military.CombatValues;
import io.github.suhass3106.civilizations.sim.military.type.Loadout;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Mount;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.Worn;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class Equipment {
	private static final double FIST = 3;
	private static final double WALK_PART = 0.7;
	private static final double GROUND_FACTOR = 2.2;

	private Equipment() {
	}

	private static MilitaryCatalog catalog() {
		return CivilizationsMod.MILITARY.catalog();
	}

	public static void wear(SoldierBody body, UnitType unit) {
		body.unit(unit.id());
		WornItems.equipment(unit).forEach(body::setItemSlot);
		CombatValues combat = catalog().combat(unit.id());
		double fromTheItem = WornItems.total(body.getMainHandItem(), EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
		set(body, Attributes.ATTACK_DAMAGE, isClose(combat) ? combat.attackDamage() - fromTheItem
			: Loadout.of(catalog(), unit.id()).bayonet().map(bayonet -> bayonet.damage() - fromTheItem).orElse(FIST));
		set(body, Attributes.MAX_HEALTH, unit.health());
		set(body, Attributes.MOVEMENT_SPEED,
			attributeFor(unit.movement().mount().map(Mount::footSpeed).orElse(unit.movement().speed())));
	}

	static double attributeFor(double blocksEachTick) {
		return Math.sqrt(blocksEachTick / GROUND_FACTOR) / WALK_PART;
	}

	private static void set(SoldierBody body, Holder<Attribute> attribute, double value) {
		body.getAttribute(attribute).setBaseValue(value);
	}

	private static boolean isClose(CombatValues combat) {
		return catalog().weapon(combat.weaponId()).filter(w -> w.weaponClass() == WeaponClass.CLOSE_COMBAT).isPresent();
	}

	public static CombatValues values(SoldierBody body) {
		CombatValues combat = catalog().combat(body.unit());
		Map<EquipmentSlot, ItemStack> items = new EnumMap<>(EquipmentSlot.class);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			if (!body.getItemBySlot(slot).isEmpty()) {
				items.put(slot, body.getItemBySlot(slot));
			}
		}
		Worn worn = WornItems.of(items);
		double weapon = WornItems.total(body.getMainHandItem(), EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
		double damage = isClose(combat) ? body.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + weapon
			: combat.attackDamage();
		return new CombatValues(body.getMaxHealth(), damage, combat.attackInterval(), combat.reach(), combat.weaponId(),
			worn.armour(), worn.toughness(), worn.knockbackResistance(), protection(body), extraDamage(body),
			worn.shield());
	}

	private static double protection(SoldierBody body) {
		return body.level() instanceof ServerLevel level
			? EnchantmentHelper.getDamageProtection(level, body, body.damageSources().mobAttack(body)) : 0;
	}

	private static double extraDamage(SoldierBody body) {
		return body.level() instanceof ServerLevel level
			? EnchantmentHelper.modifyDamage(level, body.getMainHandItem(), body, body.damageSources().mobAttack(body), 0)
			: 0;
	}
}
