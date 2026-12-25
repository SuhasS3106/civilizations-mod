package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCapture;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCare;

final class CraftCodecs {
	static final Codec<CraftCare> CARE = RecordCodecBuilder.create(i -> i.group(
		Limits.between("condition", 0, 1).optionalFieldOf("condition", 1.0).forGetter(CraftCare::condition),
		Codec.BOOL.optionalFieldOf("in_reserve", false).forGetter(CraftCare::inReserve),
		Limits.wholeAtLeastZero("reserve_days").optionalFieldOf("reserve_days", 0).forGetter(CraftCare::reserveDays),
		Codec.LONG.optionalFieldOf("ticks_to_ready", 0L).forGetter(CraftCare::ticksToReady)
	).apply(i, CraftCare::new));

	static final Codec<CraftCapture> CAPTURE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(CraftCapture::kingdomId),
		Codec.LONG.fieldOf("ticks").forGetter(CraftCapture::ticks)
	).apply(i, CraftCapture::new));

	private CraftCodecs() {
	}
}
