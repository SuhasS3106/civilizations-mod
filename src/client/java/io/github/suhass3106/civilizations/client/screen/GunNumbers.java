package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.military.gun.GunNumber;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.wispforest.owo.ui.container.FlowLayout;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

final class GunNumbers {
	static final int WIDTH = 108;
	private static final int NAME_WIDTH = 54;
	private static final double SMALLEST_CHANGE = 0.005;
	private static final List<GunNumber> SHOWN = List.of(GunNumber.DAMAGE, GunNumber.RELOAD_TICKS, GunNumber.GOOD_RANGE,
		GunNumber.SPREAD_AIMED, GunNumber.RECOIL, GunNumber.PUSH, GunNumber.AIM_TICKS, GunNumber.AIMED_WALK,
		GunNumber.AIMED_VIEW, GunNumber.CLOSE_DAMAGE);

	private GunNumbers() {
	}

	static FlowLayout of(Theme theme, GunStats before, GunStats after) {
		FlowLayout rows = Sections.column(1);
		for (GunNumber number : SHOWN) {
			FlowLayout row = Sections.row(0);
			row.child(Sections.cell(theme, "ink_muted",
				Component.translatable("civilizations.gun_number." + number.key()), NAME_WIDTH));
			row.child(Sections.cellRight(theme, token(number, before, after), text(number, before, after),
				WIDTH - NAME_WIDTH));
			rows.child(row);
		}
		return rows;
	}

	private static boolean changes(GunNumber number, GunStats before, GunStats after) {
		return Math.abs(number.of(before) - number.of(after)) > SMALLEST_CHANGE;
	}

	private static String token(GunNumber number, GunStats before, GunStats after) {
		if (!changes(number, before, after)) {
			return "ink";
		}
		return number.isBetter(number.of(before), number.of(after)) ? "positive" : "negative";
	}

	private static Component text(GunNumber number, GunStats before, GunStats after) {
		return Component.literal(changes(number, before, after)
			? value(number, before) + " → " + value(number, after) : value(number, after));
	}

	private static String value(GunNumber number, GunStats gun) {
		String value = String.format(Locale.ROOT, "%.2f", number.of(gun)).replaceAll("\\.?0+$", "");
		return number == GunNumber.DAMAGE && gun.pellets() > 1 ? gun.pellets() + "×" + value : value;
	}
}
