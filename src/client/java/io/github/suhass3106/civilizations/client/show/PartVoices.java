package io.github.suhass3106.civilizations.client.show;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.MovingPartBlockEntity;
import io.github.suhass3106.civilizations.show.Voice;
import io.github.suhass3106.civilizations.sim.show.VoiceBudget;
import io.github.suhass3106.civilizations.sim.show.VoiceBudget.Speaker;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

final class PartVoices {
	private static final int CHOICE_INTERVAL = 10;

	private record Heard(MovingPartBlockEntity part, Voice voice) {
	}

	private static List<Heard> heard = List.of();
	private static int ticks;

	private PartVoices() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(PartVoices::tick);
	}

	private static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null || client.player == null || client.isPaused() || !CivilizationsMod.CONFIG.structureSound()) {
			heard = List.of();
			return;
		}
		if (ticks++ % CHOICE_INTERVAL == 0) {
			heard = choose(client.player.getEyePosition());
		}
		heard.forEach(one -> strike(level, one));
	}

	private static List<Heard> choose(Vec3 ear) {
		List<Speaker<Heard>> speakers = new ArrayList<>();
		for (MovingPartBlockEntity part : LoadedParts.all()) {
			part.part().voices().forEach(voice -> {
				double distance = LoadedParts.distance(part, ear);
				if (distance <= voice.sound().range() && voice.sounds().test(part.buildingShow(), part.clock())) {
					BlockPos at = part.getBlockPos();
					speakers.add(new Speaker<>(new Heard(part, voice), voice.sound().name(), at.getX(), at.getY(), at.getZ(),
						distance, voice.sound().range()));
				}
			});
		}
		return VoiceBudget.nearest(speakers);
	}

	private static void strike(ClientLevel level, Heard one) {
		if (level.getGameTime() % one.voice.everyTicks() == 0 && !one.part.isRemoved()) {
			Vec3 at = Vec3.atCenterOf(one.part.getBlockPos());
			level.playLocalSound(at.x, at.y, at.z, one.voice.sound().event(), SoundSource.BLOCKS, one.voice.volume(),
				one.voice.pitch(), false);
		}
	}
}
