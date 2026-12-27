package io.github.suhass3106.civilizations.show;

import io.github.suhass3106.civilizations.sim.show.BuildingShow;
import io.github.suhass3106.civilizations.sim.show.PartClock;
import java.util.function.BiPredicate;

public record Voice(StructureSound sound, int everyTicks, float volume, float pitch,
		BiPredicate<BuildingShow, PartClock> sounds) {
	private static final BiPredicate<BuildingShow, PartClock> NOT_STOPPED = (show, clock) -> !show.isStopped();

	public static Voice always(StructureSound sound, int everyTicks, float volume, float pitch) {
		return new Voice(sound, everyTicks, volume, pitch, NOT_STOPPED);
	}

	public static Voice atWork(StructureSound sound, int everyTicks, float volume, float pitch) {
		return new Voice(sound, everyTicks, volume, pitch, (show, clock) -> show.works());
	}

	public static Voice onATrip(StructureSound sound, int everyTicks, float volume, float pitch) {
		return new Voice(sound, everyTicks, volume, pitch, (show, clock) -> !show.isStopped() && clock.isOnATrip());
	}

	public static Voice whileItRises(StructureSound sound, int everyTicks, float volume, float pitch) {
		return new Voice(sound, everyTicks, volume, pitch, (show, clock) -> !show.isStopped() && clock.rises());
	}

	public static Voice withPose(int bits, StructureSound sound, int everyTicks, float volume, float pitch) {
		return new Voice(sound, everyTicks, volume, pitch, (show, clock) -> !show.isStopped() && (show.pose() & bits) != 0);
	}

	public static Voice inPose(int pose, StructureSound sound, int everyTicks, float volume, float pitch) {
		return new Voice(sound, everyTicks, volume, pitch, (show, clock) -> !show.isStopped() && show.pose() == pose);
	}
}
