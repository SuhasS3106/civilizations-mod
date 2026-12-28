package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftEngine;
import io.github.suhass3106.civilizations.military.craft.CraftSound;
import io.github.suhass3106.civilizations.military.craft.GunPlaces;
import io.github.suhass3106.civilizations.military.craft.MissileProjectile;
import io.github.suhass3106.civilizations.military.craft.StoneProjectile;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import io.github.suhass3106.civilizations.sim.military.craft.EngineTone;
import io.github.suhass3106.civilizations.sim.show.VoiceBudget;
import io.github.suhass3106.civilizations.sim.show.VoiceBudget.Speaker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class CraftVoices {
	private static final int CHOICE_INTERVAL = 5;
	private static final String BOMB = CivilizationsMod.MOD_ID + ":bomb";
	private static final String ROCKET = CivilizationsMod.MOD_ID + ":rocket_salvo";

	private record Source(int entityId, CraftSound sound) {
	}

	private record Wanted(Source source, Entity entity, Supplier<EngineTone> tone) {
	}

	private static final Map<Source, Voice> SPEAKING = new HashMap<>();
	private static int ticks;

	private CraftVoices() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(CraftVoices::tick);
	}

	private static void tick(Minecraft client) {
		if (client.level == null || client.player == null) {
			SPEAKING.clear();
			return;
		}
		if (client.isPaused() || ticks++ % CHOICE_INTERVAL != 0) {
			return;
		}
		SPEAKING.values().removeIf(voice -> voice.isStopped() || !client.getSoundManager().isActive(voice));
		Set<Source> near = new HashSet<>();
		for (Wanted one : nearest(client)) {
			near.add(one.source());
			if (!SPEAKING.containsKey(one.source()) && one.tone().get().volume() > 0) {
				Voice voice = new Voice(one.source().sound(), one.entity(), one.tone());
				SPEAKING.put(one.source(), voice);
				client.getSoundManager().play(voice);
			}
		}
		SPEAKING.forEach((source, voice) -> voice.hear(near.contains(source)));
	}

	private static List<Wanted> nearest(Minecraft client) {
		Vec3 ear = client.player.getEyePosition();
		List<Speaker<Wanted>> speakers = new ArrayList<>();
		for (Entity entity : client.level.entitiesForRendering()) {
			for (Wanted one : wanted(entity)) {
				if (one.tone().get().volume() > 0) {
					speakers.add(new Speaker<>(one, one.source().sound().name(), entity.getX(), entity.getY(),
						entity.getZ(), entity.position().distanceTo(ear), one.source().sound().range()));
				}
			}
		}
		addDroneNoise(client, speakers);
		addMissileAudio(client, speakers);
		return VoiceBudget.nearest(speakers, VoiceBudget.MAX_CRAFT_VOICES);
	}

	private static List<Wanted> wanted(Entity entity) {
		return switch (entity) {
			case CraftBody body -> ofACraft(body);
			case MissileProjectile missile -> List.of(wanted(CraftSound.MISSILE_FLIGHT, missile, () -> new EngineTone(1, 1)));
			case StoneProjectile shot when shot.load().equals(ROCKET) ->
				List.of(wanted(CraftSound.MISSILE_FLIGHT, shot, () -> new EngineTone(1, 1)));
			case StoneProjectile shot when shot.load().equals(BOMB) -> List.of(wanted(CraftSound.FALLING_BOMB, shot,
				() -> EngineTone.fallingBomb(-shot.getDeltaMovement().y)));
			default -> List.of();
		};
	}

	private static List<Wanted> ofACraft(CraftBody body) {
		List<Wanted> wanted = new ArrayList<>();
		String model = body.shape().model();
		CraftEngine engine = CraftEngine.of(model);
		engine.sound().ifPresent(sound -> wanted.add(wanted(sound, body, () -> EngineTone.engine(body.kind(),
			body.engineRuns(), body.speedShare()).higher(engine.pitch()))));
		if (body.boosts()) {
			wanted.add(wanted(CraftSound.BOOSTER, body, () -> EngineTone.booster(body.boosts())));
		}
		if (GunPlaces.main(model).filter(barrel -> barrel.mount() == Barrel.Mount.TURRET).isPresent()) {
			wanted.add(wanted(CraftSound.TURRET, body, () -> EngineTone.turret(
				Mth.wrapDegrees(body.moves(1).aimYaw() - body.moves(0).aimYaw()))));
		}
		return wanted;
	}

	private static Wanted wanted(CraftSound sound, Entity entity, Supplier<EngineTone> tone) {
		return new Wanted(new Source(entity.getId(), sound), entity, tone);
	}

	private static void addDroneNoise(Minecraft client, List<Speaker<Wanted>> speakers) {
		if (RemoteCamera.signalLostTicks() > 0) {
			Wanted noise = wanted(CraftSound.RADIO_NOISE, client.player, () -> new EngineTone(0.8F, 1.0F));
			speakers.add(new Speaker<>(noise, CraftSound.RADIO_NOISE.name(), client.player.getX(),
				client.player.getY(), client.player.getZ(), 0, CraftSound.RADIO_NOISE.range()));
			return;
		}
		DroneSeat.active().ifPresent(drone -> {
			float strength = SignalNoise.strength(DroneLink.signal(client.player.position().distanceTo(drone.position())));
			if (strength > 0.0F) {
				Wanted noise = wanted(CraftSound.RADIO_NOISE, client.player, () -> new EngineTone(strength, 1.0F));
				speakers.add(new Speaker<>(noise, CraftSound.RADIO_NOISE.name(), client.player.getX(),
					client.player.getY(), client.player.getZ(), 0, CraftSound.RADIO_NOISE.range()));
			}
		});
	}

	private static void addMissileAudio(Minecraft client, List<Speaker<Wanted>> speakers) {
		if (MissileSeat.impactNoiseTicks() > 0) {
			Wanted noise = wanted(CraftSound.RADIO_NOISE, client.player, () -> new EngineTone(0.8F, 1.0F));
			speakers.add(new Speaker<>(noise, CraftSound.RADIO_NOISE.name(), client.player.getX(),
				client.player.getY(), client.player.getZ(), 0, CraftSound.RADIO_NOISE.range()));
		}
		MissileSeat.active().ifPresent(missile -> {
			Wanted flight = wanted(CraftSound.MISSILE_FLIGHT, missile, () -> new EngineTone(1.0F, 1.0F));
			speakers.add(new Speaker<>(flight, CraftSound.MISSILE_FLIGHT.name(), missile.getX(),
				missile.getY(), missile.getZ(), 0, CraftSound.MISSILE_FLIGHT.range()));
		});
	}
}
