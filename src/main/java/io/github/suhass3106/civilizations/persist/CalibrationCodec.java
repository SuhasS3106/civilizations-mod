package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.ClassValues;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.Values;
import io.github.suhass3106.civilizations.sim.military.battle.Ground;
import io.github.suhass3106.civilizations.sim.military.battle.Zone;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CalibrationCodec {
	private static final Codec<List<Double>> HIT_CHANCE = Limits.between("hit_chance", 0, 1).listOf()
		.validate(list -> list.size() == Calibration.DISTANCES ? DataResult.success(list)
			: DataResult.error(() -> "hit_chance needs " + Calibration.DISTANCES + " values: " + list));

	private static final Codec<Values> VALUES = RecordCodecBuilder.create(i -> i.group(
		Limits.between("contact", 0, 1).fieldOf("contact").forGetter(Values::contact),
		HIT_CHANCE.fieldOf("hit_chance").forGetter(Values::hitChance),
		Limits.between("shield_share", 0, 1).fieldOf("shield_share").forGetter(Values::shieldShare),
		Limits.atLeastZero("gap_ticks").fieldOf("gap_ticks").forGetter(Values::gapTicks),
		Limits.atLeastZero("blast_count").fieldOf("blast_count").forGetter(Values::blastCount),
		Limits.aboveZero("closing_ticks").fieldOf("closing_ticks").forGetter(Values::closingTicks)
	).apply(i, Values::new));

	private static final Codec<ClassValues> CLASS = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(Zone.class).listOf().fieldOf("reaches").forGetter(c -> c.reaches().stream().sorted().toList()),
		Codec.unboundedMap(Limits.oneOf(Ground.class), VALUES)
			.validate(map -> map.containsKey(Ground.OPEN) ? DataResult.success(map)
				: DataResult.error(() -> "a calibration needs open ground"))
			.fieldOf("grounds").forGetter(ClassValues::grounds)
	).apply(i, (reaches, grounds) -> new ClassValues(Set.copyOf(reaches), grounds)));

	public static final Codec<Map<WeaponClass, ClassValues>> CALIBRATION =
		Codec.unboundedMap(Limits.oneOf(WeaponClass.class), CLASS)
			.validate(map -> map.isEmpty() ? DataResult.error(() -> "a calibration needs a weapon class")
				: DataResult.success(map));

	private CalibrationCodec() {
	}
}
