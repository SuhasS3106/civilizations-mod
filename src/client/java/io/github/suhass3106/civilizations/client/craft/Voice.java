package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.military.craft.CraftSound;
import io.github.suhass3106.civilizations.sim.military.craft.EngineTone;
import java.util.function.Supplier;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

final class Voice extends AbstractTickableSoundInstance {
	private static final double CHANGE = 0.2;
	private static final double UNHEARD = 0.01;
	private static final int QUIET_TICKS = 40;

	private final Entity speaker;
	private final Supplier<EngineTone> wanted;
	private EngineTone tone = EngineTone.SILENT;
	private boolean released;
	private int quietTicks;

	Voice(CraftSound sound, Entity speaker, Supplier<EngineTone> wanted) {
		super(sound.event(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
		this.speaker = speaker;
		this.wanted = wanted;
		looping = true;
		delay = 0;
		volume = 0;
		pitch = (float) wanted.get().pitch();
		tone = new EngineTone(0, pitch);
		follow();
	}

	void hear(boolean isNear) {
		released = !isNear;
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}

	@Override
	public void tick() {
		if (speaker.isRemoved()) {
			stop();
			return;
		}
		follow();
		tone = tone.towards(released ? EngineTone.SILENT : wanted.get(), CHANGE);
		volume = (float) tone.volume();
		pitch = (float) tone.pitch();
		quietTicks = tone.volume() < UNHEARD ? quietTicks + 1 : 0;
		if (quietTicks > QUIET_TICKS) {
			stop();
		}
	}

	private void follow() {
		x = speaker.getX();
		y = speaker.getY();
		z = speaker.getZ();
	}
}
