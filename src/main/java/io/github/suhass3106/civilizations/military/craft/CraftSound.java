package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.battle.Zone;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public enum CraftSound {
	ENGINE_TRACKS(64),
	ENGINE_TRUCK(48),
	ENGINE_STEAM(96),
	ENGINE_PROPELLER(128),
	ENGINE_BOMBER(160),
	ENGINE_JET(192),
	ENGINE_ROTOR(128),
	ENGINE_SHIP(96),
	ENGINE_BOAT(64),
	ENGINE_DRONE(32),
	BOOSTER(256),
	TURRET(32),
	MISSILE_FLIGHT(96),
	FALLING_BOMB(128),
	SHOT_CANNON(160),
	SHOT_HEAVY(224),
	SHOT_AUTOCANNON(128),
	SHOT_MACHINE_GUN(96),
	SHOT_MISSILE(128),
	SHOT_CATAPULT(48),
	SHOT_WATER(48),
	BOMB_RELEASE(32),
	READY(16),
	HIT(64),
	CRASH(96),
	EXPLOSION(96),
	FAR_EXPLOSION(320),
	RADIO_NOISE(16);

	private static final double HEAVY_BLAST = 3;

	private final int range;
	private final SoundEvent event;

	CraftSound(int range) {
		this.range = range;
		event = SoundEvent.createFixedRangeEvent(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID,
			"craft." + name().toLowerCase(Locale.ROOT)), range);
	}

	public static void register() {
		for (CraftSound sound : values()) {
			Registry.register(BuiltInRegistries.SOUND_EVENT, sound.event.location(), sound.event);
		}
	}

	public int range() {
		return range;
	}

	public SoundEvent event() {
		return event;
	}

	public static CraftSound shotOf(WeaponType weapon) {
		if (weapon.ammunition().equals(WeaponType.NO_AMMUNITION)) {
			return SHOT_CATAPULT;
		}
		if (weapon.guided() || weapon.aim().salvo() > 1) {
			return SHOT_MISSILE;
		}
		if (weapon.weaponClass() == WeaponClass.BOMB) {
			return BOMB_RELEASE;
		}
		if (weapon.zones().filter(zones -> zones.hits().equals(Set.of(Zone.SEA))).isPresent()) {
			return SHOT_WATER;
		}
		if (!weapon.heavy()) {
			return weapon.ammunitionPerShot() > 1 ? SHOT_AUTOCANNON : SHOT_MACHINE_GUN;
		}
		return weapon.blast().map(Blast::power).orElse(0.0) >= HEAVY_BLAST ? SHOT_HEAVY : SHOT_CANNON;
	}

	public boolean hasAFlash() {
		return this == SHOT_CANNON || this == SHOT_HEAVY || this == SHOT_AUTOCANNON || this == SHOT_MACHINE_GUN;
	}

	public static Optional<CraftSound> explosionAt(double distance) {
		if (distance > FAR_EXPLOSION.range) {
			return Optional.empty();
		}
		return Optional.of(distance > EXPLOSION.range ? FAR_EXPLOSION : EXPLOSION);
	}
}
