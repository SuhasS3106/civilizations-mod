package io.github.suhass3106.civilizations.client.input;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class CivKeys {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "main"));

	public static final KeyMapping ROTATE = register("rotate", RawKeys.ROTATE);
	public static final KeyMapping CONFIRM = register("confirm", RawKeys.CONFIRM);
	public static final KeyMapping CANCEL = register("cancel", RawKeys.CANCEL);

	public static final KeyMapping ROYAL = register("royal", RawKeys.ROYAL);
	public static final KeyMapping RELOAD = register("reload", RawKeys.RELOAD);
	public static final KeyMapping SQUAD_STATS = register("squad_stats", RawKeys.SQUAD_STATS);
	public static final KeyMapping AIRCRAFT_VIEW = register("aircraft_view", RawKeys.AIRCRAFT_VIEW);
	public static final KeyMapping LEAVE_AIRCRAFT = register("leave_aircraft", RawKeys.LEAVE_AIRCRAFT);
	public static final KeyMapping LOOK_AROUND = register("look_around", RawKeys.LOOK_AROUND);
	public static final KeyMapping NEXT_SEAT = register("next_seat", RawKeys.NEXT_SEAT);
	public static final KeyMapping SEAT_YES = register("seat_yes", RawKeys.SEAT_YES);
	public static final KeyMapping SEAT_NO = register("seat_no", RawKeys.SEAT_NO);
	public static final KeyMapping[] SEATS = registerSeats();

	private CivKeys() {
	}

	private static KeyMapping register(String name, int defaultKey) {
		return KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key." + CivilizationsMod.MOD_ID + "." + name, defaultKey, CATEGORY));
	}

	private static KeyMapping[] registerSeats() {
		KeyMapping[] keys = new KeyMapping[RawKeys.SEATS.length];
		for (int i = 0; i < RawKeys.SEATS.length; i++) {
			keys[i] = register("seat_" + (i + 1), RawKeys.SEATS[i]);
		}
		return keys;
	}

	public static void load() {
	}
}
