package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import java.util.List;

public final class WeaponCodecs {
	public static final Codec<GunStats> GUN = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(GunStats::id),
		atLeastZero("damage").fieldOf("damage").forGetter(GunStats::damage),
		atLeastOne("pellets").optionalFieldOf("pellets", 1).forGetter(GunStats::pellets),
		atLeastOne("shots").fieldOf("shots").forGetter(GunStats::shots),
		atLeastOne("reload_ticks").fieldOf("reload_ticks").forGetter(GunStats::reloadTicks),
		atLeastOne("fire_interval_ticks").fieldOf("fire_interval_ticks").forGetter(GunStats::fireIntervalTicks),
		aboveZero("good_range").fieldOf("good_range").forGetter(GunStats::goodRange),
		aboveZero("speed").fieldOf("speed").forGetter(GunStats::speed),
		atLeastZero("gravity").fieldOf("gravity").forGetter(GunStats::gravity),
		atLeastZero("spread_aimed").fieldOf("spread_aimed").forGetter(GunStats::spreadAimed),
		atLeastZero("spread_hip").fieldOf("spread_hip").forGetter(GunStats::spreadHip),
		atLeastZero("recoil").optionalFieldOf("recoil", 0.0).forGetter(GunStats::recoil),
		atLeastZero("push").optionalFieldOf("push", 0.0).forGetter(GunStats::push),
		Codec.STRING.fieldOf("ammunition").forGetter(GunStats::ammunition),
		Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(GunStats::slots)
	).apply(i, GunStats::new));

	private WeaponCodecs() {
	}

	private static Codec<Double> atLeastZero(String field) {
		return Codec.DOUBLE.validate(value -> value >= 0 ? DataResult.success(value)
			: DataResult.error(() -> field + " must not be negative: " + value));
	}

	private static Codec<Double> aboveZero(String field) {
		return Codec.DOUBLE.validate(value -> value > 0 ? DataResult.success(value)
			: DataResult.error(() -> field + " must be above zero: " + value));
	}

	private static Codec<Integer> atLeastOne(String field) {
		return Codec.INT.validate(value -> value >= 1 ? DataResult.success(value)
			: DataResult.error(() -> field + " must be at least one: " + value));
	}
}
