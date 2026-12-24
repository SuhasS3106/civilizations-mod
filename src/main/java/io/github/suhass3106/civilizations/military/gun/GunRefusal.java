package io.github.suhass3106.civilizations.military.gun;

import java.util.Locale;
import net.minecraft.network.chat.Component;

public enum GunRefusal {
	NO_KINGDOM,
	NO_TOPIC,
	WRONG_PARTS,
	NO_GUN,
	WRONG_SLOT,
	TABLE_IN_USE;

	public Component text() {
		return Component.translatable("civilizations.gun_table.refused." + name().toLowerCase(Locale.ROOT));
	}
}
