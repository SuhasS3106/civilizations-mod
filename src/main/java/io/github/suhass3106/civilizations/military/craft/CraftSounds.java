package io.github.suhass3106.civilizations.military.craft;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public final class CraftSounds {
	private static final float PITCH_CHANGE = 0.12F;
	private static final double SMALL_BLAST_PITCH = 1.3;
	private static final double PITCH_FOR_ONE_POWER = 0.09;
	private static final double LOWEST_PITCH = 0.75;

	private CraftSounds() {
	}

	public static void play(ServerLevel level, Vec3 place, CraftSound sound, float volume, float pitch) {
		level.playSound(null, place.x, place.y, place.z, sound.event(), SoundSource.BLOCKS, volume,
			varied(level, pitch));
	}

	public static void explosion(ServerLevel level, Vec3 place, double power) {
		float pitch = varied(level, (float) Math.max(LOWEST_PITCH, SMALL_BLAST_PITCH - power * PITCH_FOR_ONE_POWER));
		long seed = level.getRandom().nextLong();
		level.players().forEach(player -> CraftSound.explosionAt(player.position().distanceTo(place))
			.ifPresent(sound -> player.connection.send(new ClientboundSoundPacket(
				BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound.event()), SoundSource.BLOCKS, place.x, place.y, place.z,
				1, pitch, seed))));
	}

	private static float varied(ServerLevel level, float pitch) {
		return pitch * (1 + (level.getRandom().nextFloat() - 0.5F) * PITCH_CHANGE);
	}
}
