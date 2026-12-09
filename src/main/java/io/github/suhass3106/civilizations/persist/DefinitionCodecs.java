package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Requirement;
import java.util.List;

public final class DefinitionCodecs {
	private static final String COINS = "civilizations:coins";
	private static final String BUILDING_COUNT = "civilizations:building_count";

	public static final Codec<Effects> EFFECTS = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("beds", 0).forGetter(Effects::beds),
		Codec.INT.optionalFieldOf("job_slots", 0).forGetter(Effects::jobSlots),
		Codec.INT.optionalFieldOf("food_per_day", 0).forGetter(Effects::foodPerDay),
		Codec.INT.optionalFieldOf("build_radius", 0).forGetter(Effects::buildRadius),
		Codec.BOOL.optionalFieldOf("seat_of_government", false).forGetter(Effects::seatOfGovernment),
		Codec.INT.optionalFieldOf("storage", 0).forGetter(Effects::storage)
	).apply(i, Effects::new));

	private static final MapCodec<CoinsCost> COINS_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.LONG.validate(DefinitionCodecs::nonNegative).fieldOf("amount").forGetter(CoinsCost::amount)
	).apply(i, CoinsCost::new));

	private static final MapCodec<BuildingCountRequirement> BUILDING_COUNT_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.STRING.fieldOf("building").forGetter(BuildingCountRequirement::building),
		Codec.INT.fieldOf("min").forGetter(BuildingCountRequirement::min)
	).apply(i, BuildingCountRequirement::new));

	public static final Codec<Cost> COST = Codec.STRING
		.validate(key -> knownKey(key, COINS, "cost"))
		.dispatch("type", DefinitionCodecs::costKey, DefinitionCodecs::costCodec);

	public static final Codec<Requirement> REQUIREMENT = Codec.STRING
		.validate(key -> knownKey(key, BUILDING_COUNT, "requirement"))
		.dispatch("type", DefinitionCodecs::requirementKey, DefinitionCodecs::requirementCodec);

	public static final Codec<LevelDefinition> LEVEL = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("template").forGetter(LevelDefinition::template),
		COST.listOf().optionalFieldOf("cost", List.of()).forGetter(LevelDefinition::cost),
		REQUIREMENT.listOf().optionalFieldOf("requires", List.of()).forGetter(LevelDefinition::requires),
		EFFECTS.optionalFieldOf("effects", Effects.NONE).forGetter(LevelDefinition::effects)
	).apply(i, LevelDefinition::new));

	public static final Codec<BuildingDefinition> BUILDING = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(BuildingDefinition::id),
		Codec.STRING.fieldOf("category").forGetter(BuildingDefinition::category),
		LEVEL.listOf().validate(DefinitionCodecs::nonEmpty).fieldOf("levels").forGetter(BuildingDefinition::levels),
		Codec.INT.optionalFieldOf("buffer", 0).forGetter(BuildingDefinition::buffer)
	).apply(i, BuildingDefinition::new));

	private DefinitionCodecs() {
	}

	private static DataResult<Long> nonNegative(long amount) {
		return amount >= 0 ? DataResult.success(amount) : DataResult.error(() -> "amount must not be negative: " + amount);
	}

	private static DataResult<String> knownKey(String key, String known, String kind) {
		return key.equals(known) ? DataResult.success(key) : DataResult.error(() -> "unknown " + kind + " type: " + key);
	}

	private static <T> DataResult<List<T>> nonEmpty(List<T> list) {
		return list.isEmpty() ? DataResult.error(() -> "levels must not be empty") : DataResult.success(list);
	}

	private static String costKey(Cost cost) {
		return switch (cost) {
			case CoinsCost ignored -> COINS;
		};
	}

	private static MapCodec<? extends Cost> costCodec(String key) {
		return switch (key) {
			case COINS -> COINS_CODEC;
			default -> throw new IllegalArgumentException("unknown cost type: " + key);
		};
	}

	private static String requirementKey(Requirement requirement) {
		return switch (requirement) {
			case BuildingCountRequirement ignored -> BUILDING_COUNT;
		};
	}

	private static MapCodec<? extends Requirement> requirementCodec(String key) {
		return switch (key) {
			case BUILDING_COUNT -> BUILDING_COUNT_CODEC;
			default -> throw new IllegalArgumentException("unknown requirement type: " + key);
		};
	}
}
