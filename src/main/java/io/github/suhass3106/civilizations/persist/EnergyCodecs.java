package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.economy.EnergySource;

public final class EnergyCodecs {
	public static final Codec<EnergySource> SOURCE = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("item").forGetter(EnergySource::item),
		Limits.longAtLeastOne("units").fieldOf("units").forGetter(EnergySource::units)
	).apply(i, EnergySource::new));

	private EnergyCodecs() {
	}
}
