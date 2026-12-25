package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Locale;

final class Limits {
	private Limits() {
	}

	static Codec<Double> atLeastZero(String field) {
		return Codec.DOUBLE.validate(value -> value >= 0 ? DataResult.success(value)
			: DataResult.error(() -> field + " must not be negative: " + value));
	}

	static Codec<Double> aboveZero(String field) {
		return Codec.DOUBLE.validate(value -> value > 0 ? DataResult.success(value)
			: DataResult.error(() -> field + " must be above zero: " + value));
	}

	static Codec<Double> between(String field, double low, double high) {
		return Codec.DOUBLE.validate(value -> value >= low && value <= high ? DataResult.success(value)
			: DataResult.error(() -> field + " must be from " + low + " to " + high + ": " + value));
	}

	static Codec<Integer> atLeastOne(String field) {
		return Codec.INT.validate(value -> value >= 1 ? DataResult.success(value)
			: DataResult.error(() -> field + " must be at least one: " + value));
	}

	static Codec<Long> longAtLeastOne(String field) {
		return Codec.LONG.validate(value -> value >= 1 ? DataResult.success(value)
			: DataResult.error(() -> field + " must be at least one: " + value));
	}

	static Codec<Integer> wholeAtLeastZero(String field) {
		return Codec.INT.validate(value -> value >= 0 ? DataResult.success(value)
			: DataResult.error(() -> field + " must not be negative: " + value));
	}

	static <E extends Enum<E>> Codec<E> oneOf(Class<E> type) {
		return Codec.STRING.comapFlatMap(name -> parse(type, name), value -> value.name().toLowerCase(Locale.ROOT));
	}

	private static <E extends Enum<E>> DataResult<E> parse(Class<E> type, String name) {
		try {
			return DataResult.success(Enum.valueOf(type, name.toUpperCase(Locale.ROOT)));
		} catch (IllegalArgumentException e) {
			return DataResult.error(() -> "Unknown " + type.getSimpleName() + ": " + name);
		}
	}
}
