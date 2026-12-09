package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.construction.Effects;

public final class DefinitionCodecs {
	public static final Codec<Effects> EFFECTS = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("beds", 0).forGetter(Effects::beds),
		Codec.INT.optionalFieldOf("job_slots", 0).forGetter(Effects::jobSlots),
		Codec.INT.optionalFieldOf("food_per_day", 0).forGetter(Effects::foodPerDay),
		Codec.INT.optionalFieldOf("build_radius", 0).forGetter(Effects::buildRadius),
		Codec.BOOL.optionalFieldOf("seat_of_government", false).forGetter(Effects::seatOfGovernment),
		Codec.INT.optionalFieldOf("storage", 0).forGetter(Effects::storage)
	).apply(i, Effects::new));

	private DefinitionCodecs() {
	}
}
