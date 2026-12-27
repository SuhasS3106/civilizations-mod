package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.show.StructureSound;
import io.github.suhass3106.civilizations.show.Voice;
import io.github.suhass3106.civilizations.sim.show.PartMove;
import io.github.suhass3106.civilizations.sim.show.PartMove.Axis;
import io.github.suhass3106.civilizations.sim.show.TownShow;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;

public enum MovingPart implements StringRepresentable {
	RADAR_DISH(PartMove.radar(12, 0), MovingPart.FAR, Voice.always(StructureSound.RADAR_MOTOR, 80, 0.25F, 0.6F)),
	WATER_WHEEL(PartMove.turns(Axis.X, 10), MovingPart.FAR, Voice.always(StructureSound.WATER_WHEEL, 50, 0.6F, 0.8F)),

	MARKET_NOISE(Voice.atWork(StructureSound.MARKET_VOICES, 70, 0.4F, 1F)),
	FOUNTAIN_NOISE(Voice.inPose(0, StructureSound.WATER, 60, 0.6F, 1.1F)),
	MILLSTONE_NOISE(Voice.atWork(StructureSound.MILLSTONE, 60, 0.6F, 0.5F)),
	FORGE_NOISE(Voice.atWork(StructureSound.FORGE, 30, 1F, 0.8F)),
	STEEL_NOISE(Voice.atWork(StructureSound.STEEL_ROAR, 40, 1F, 0.5F),
		Voice.atWork(StructureSound.STEEL_POUR, 300, 0.7F, 0.5F)),
	GRINDSTONE_NOISE(Voice.atWork(StructureSound.GRINDSTONE, 90, 0.4F, 1.1F)),
	HAMMER_NOISE(Voice.atWork(StructureSound.HAMMER, 50, 0.3F, 1.2F)),
	RIVET_NOISE(Voice.atWork(StructureSound.RIVETS, 34, 0.3F, 1.5F)),
	FLARE_NOISE(Voice.atWork(StructureSound.FLARE, 40, 0.8F, 0.6F)),
	TURBINE_NOISE(Voice.atWork(StructureSound.TURBINE, 80, 1F, 0.7F)),
	RELAY_NOISE(Voice.atWork(StructureSound.RELAYS, 24, 0.3F, 1.6F)),
	PAGE_NOISE(Voice.atWork(StructureSound.PAGES, 110, 0.5F, 0.9F)),
	BUBBLE_NOISE(Voice.atWork(StructureSound.BUBBLES, 60, 0.7F, 1.2F)),
	WARD_NOISE(Voice.atWork(StructureSound.WATER, 100, 0.2F, 1.4F)),
	HORSE_NOISE(Voice.inPose(1, StructureSound.HORSES, 240, 0.4F, 1F)),
	TRAINING_NOISE(Voice.inPose(1, StructureSound.TRAINING, 36, 0.5F, 1.1F)),
	PLATFORM_NOISE(Voice.withPose(TownShow.TRAIN_DOCKED, StructureSound.PLATFORM_VOICES, 60, 0.4F, 1.1F));

	public static final int FAR = 128;
	public static final int NEAR = 64;

	private final PartMove move;
	private final int reach;
	private final List<Voice> voices;
	private final String name = name().toLowerCase(Locale.ROOT);

	MovingPart(PartMove move, int reach, Voice... voices) {
		this.move = move;
		this.reach = reach;
		this.voices = List.of(voices);
	}

	MovingPart(Voice... voices) {
		this(PartMove.still(), 0, voices);
	}

	public PartMove move() {
		return move;
	}

	public int reach() {
		return reach;
	}

	public List<Voice> voices() {
		return voices;
	}

	public boolean hasAShape() {
		return reach > 0;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
