package io.github.suhass3106.civilizations.military.bench;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class BenchEquipment {
	private BenchEquipment() {
	}

	static void equip(LivingEntity body, BenchPlace place) {
		wear(body, EquipmentSlot.MAINHAND, place.archer() ? Items.BOW : Items.IRON_SWORD);
		if (place.armoured()) {
			wear(body, EquipmentSlot.HEAD, Items.IRON_HELMET);
			wear(body, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
			wear(body, EquipmentSlot.LEGS, Items.IRON_LEGGINGS);
			wear(body, EquipmentSlot.FEET, Items.IRON_BOOTS);
		}
		if (place.shield()) {
			wear(body, EquipmentSlot.OFFHAND, Items.SHIELD);
		}
	}

	private static void wear(LivingEntity body, EquipmentSlot slot, Item item) {
		body.setItemSlot(slot, new ItemStack(item));
	}
}
