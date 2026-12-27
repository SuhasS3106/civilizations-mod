package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.Locale;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public enum StructureSound {
	TOWN_BELL(StructureSound.WHOLE_TOWN),
	ALARM_HORN(StructureSound.WHOLE_TOWN),
	AIR_SIREN(StructureSound.WHOLE_TOWN),
	SHIP_HORN(StructureSound.WHOLE_TOWN),
	MISSILE_LAUNCH(StructureSound.WHOLE_TOWN),
	PORTAL_GUARD(StructureSound.WHOLE_TOWN),
	SMALL_BELL,
	PLATFORM_BELL,
	SIGNAL_LEVER,
	TOPIC_CHIME,
	GATE_OPEN,
	GATE_CLOSE,
	MARKET_VOICES,
	PLATFORM_VOICES,
	WATER,
	WATER_WHEEL,
	MILLSTONE,
	FORGE,
	STEEL_ROAR,
	STEEL_POUR,
	GRINDSTONE,
	HAMMER,
	RIVETS,
	SAW,
	PICKAXE,
	CHAIN,
	ROPE,
	PUMP_STROKE,
	GAS_HISS,
	FLARE,
	TURBINE,
	RELAYS,
	PAGES,
	BUBBLES,
	HORSES,
	TRAINING,
	MORSE,
	RADIO_TONES,
	RADAR_MOTOR,
	RADAR_PING,
	WINCH,
	CLOCK_TICK,
	CRYSTAL,
	PORTAL_WAVE,
	HALL_DOORS,
	MISSILE_LOCK,
	HYDRAULICS;

	public static final float NEAR = 24;
	private static final float WHOLE_TOWN = 96;

	private final SoundEvent event;

	StructureSound() {
		this(StructureSound.NEAR);
	}

	StructureSound(float range) {
		Identifier id = Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID,
			"structure." + name().toLowerCase(Locale.ROOT));
		event = SoundEvent.createFixedRangeEvent(id, range);
	}

	public SoundEvent event() {
		return event;
	}

	public float range() {
		return event.getRange(1);
	}

	public static void register() {
		for (StructureSound sound : values()) {
			Registry.register(BuiltInRegistries.SOUND_EVENT, sound.event.location(), sound.event);
		}
	}
}
