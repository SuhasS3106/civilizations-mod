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
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Requirement;
import io.github.suhass3106.civilizations.sim.construction.ResearchRequirement;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.Recipe;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class DefinitionCodecs {
	private static final String COINS = "civilizations:coins";
	private static final String GOODS = "civilizations:goods";
	private static final String BUILDING_COUNT = "civilizations:building_count";
	private static final String RESEARCH = "civilizations:research";

	private static final Codec<Long> POSITIVE = Codec.LONG.validate(value ->
		value > 0 ? DataResult.success(value) : DataResult.error(() -> "must be more than 0: " + value));
	private static final Codec<String> GOOD = Codec.STRING.validate(good ->
		Goods.isKnown(good) ? DataResult.success(good) : DataResult.error(() -> "unknown good " + good));

	private static final Codec<Recipe> RECIPE = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(GOOD, POSITIVE).fieldOf("uses").forGetter(Recipe::uses),
		Codec.LONG.validate(DefinitionCodecs::nonNegative).optionalFieldOf("energy", 0L).forGetter(Recipe::energy),
		GOOD.fieldOf("makes").forGetter(Recipe::makes),
		POSITIVE.optionalFieldOf("amount", 1L).forGetter(Recipe::amount),
		POSITIVE.fieldOf("times_per_day").forGetter(Recipe::timesPerDay)
	).apply(i, Recipe::new));

	private static final Codec<Vec3d> TEMPLATE_PLACE = Codec.DOUBLE.listOf(3, 3).xmap(
		list -> new Vec3d(list.get(0), list.get(1), list.get(2)), place -> List.of(place.x(), place.y(), place.z()));
	private static final Codec<RunwayPlan> RUNWAY = RecordCodecBuilder.create(i -> i.group(
		TEMPLATE_PLACE.fieldOf("start").forGetter(RunwayPlan::start),
		TEMPLATE_PLACE.fieldOf("end").forGetter(RunwayPlan::end),
		TEMPLATE_PLACE.listOf().fieldOf("places").forGetter(RunwayPlan::places),
		Codec.BOOL.optionalFieldOf("rope", false).forGetter(RunwayPlan::rope)
	).apply(i, RunwayPlan::new));

	private static final MapCodec<Works> WORKS = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.LONG.optionalFieldOf("cartridges_per_day", 0L).forGetter(Works::cartridgesPerDay),
		Codec.LONG.optionalFieldOf("shells_per_day", 0L).forGetter(Works::shellsPerDay),
		Codec.STRING.optionalFieldOf("post", Works.NO_POST).forGetter(Works::post),
		Codec.DOUBLE.optionalFieldOf("column_health", Works.USUAL_COLUMN_HEALTH).forGetter(Works::columnHealth),
		RECIPE.listOf().optionalFieldOf("recipes", List.of()).forGetter(Works::recipes),
		RUNWAY.optionalFieldOf("runway").forGetter(Works::runway),
		Codec.LONG.optionalFieldOf("energy_per_day", 0L).forGetter(Works::energyPerDay),
		Codec.DOUBLE.optionalFieldOf("radar_range", 0.0).forGetter(Works::radarRange)
	).apply(i, Works::new));

	private static final MapCodec<Effects> TOWN_EFFECTS = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.INT.optionalFieldOf("beds", 0).forGetter(Effects::beds),
		Codec.INT.optionalFieldOf("job_slots", 0).forGetter(Effects::jobSlots),
		Codec.INT.optionalFieldOf("food_per_day", 0).forGetter(Effects::foodPerDay),
		Codec.INT.optionalFieldOf("build_radius", 0).forGetter(Effects::buildRadius),
		Codec.BOOL.optionalFieldOf("seat_of_government", false).forGetter(Effects::seatOfGovernment),
		Codec.INT.optionalFieldOf("storage", 0).forGetter(Effects::storage),
		Codec.INT.optionalFieldOf("staff", 0).forGetter(Effects::staff),
		Codec.STRING.optionalFieldOf("produces").forGetter(e -> Optional.ofNullable(e.produces())),
		Codec.LONG.optionalFieldOf("produces_per_day", 0L).forGetter(Effects::producesPerDay),
		Codec.LONG.optionalFieldOf("refines_per_day", 0L).forGetter(Effects::refinesPerDay),
		Codec.LONG.optionalFieldOf("powder_per_day", 0L).forGetter(Effects::powderPerDay),
		Codec.INT.optionalFieldOf("gunsmiths", 0).forGetter(Effects::gunsmiths),
		Codec.INT.optionalFieldOf("soldiers", 0).forGetter(Effects::soldiers),
		Codec.INT.optionalFieldOf("heals_per_day", 0).forGetter(Effects::healsPerDay),
		Codec.LONG.optionalFieldOf("light_ammunition_per_day", 0L).forGetter(Effects::lightAmmunitionPerDay),
		Codec.INT.optionalFieldOf("parking", 0).forGetter(Effects::parking)
	).apply(i, (beds, jobSlots, food, radius, seat, storage, staff, produces, perDay, refines, powder, gunsmiths,
			soldiers, heals, lightAmmunition, parking) ->
		new Effects(beds, jobSlots, food, radius, seat, storage, staff, produces.orElse(null), perDay, refines, powder,
			gunsmiths, soldiers, heals, lightAmmunition, parking)));

	public static final Codec<Effects> EFFECTS = RecordCodecBuilder.create(i -> i.group(
		TOWN_EFFECTS.forGetter(effects -> effects),
		WORKS.forGetter(Effects::works),
		Limits.oneOf(Stop.class).listOf().optionalFieldOf("stops", List.of())
			.<Set<Stop>>xmap(Set::copyOf, stops -> stops.stream().sorted().toList()).forGetter(Effects::stops)
	).apply(i, Effects::with));

	private static final MapCodec<CoinsCost> COINS_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.LONG.validate(DefinitionCodecs::nonNegative).fieldOf("amount").forGetter(CoinsCost::amount)
	).apply(i, CoinsCost::new));

	private static final MapCodec<GoodsCost> GOODS_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.STRING.fieldOf("good").forGetter(GoodsCost::good),
		Codec.LONG.validate(DefinitionCodecs::nonNegative).fieldOf("amount").forGetter(GoodsCost::amount)
	).apply(i, GoodsCost::new));

	private static final MapCodec<BuildingCountRequirement> BUILDING_COUNT_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.STRING.fieldOf("building").forGetter(BuildingCountRequirement::building),
		Codec.INT.validate(value -> nonNegativeInt(value, "min")).fieldOf("min").forGetter(BuildingCountRequirement::min)
	).apply(i, BuildingCountRequirement::new));

	private static final Map<String, MapCodec<? extends Cost>> COST_CODECS = Map.of(COINS, COINS_CODEC, GOODS, GOODS_CODEC);

	private static final Map<String, MapCodec<? extends Requirement>> REQUIREMENT_CODECS =
		Map.of(BUILDING_COUNT, BUILDING_COUNT_CODEC,
			RESEARCH, Codec.STRING.fieldOf("topic").xmap(ResearchRequirement::new, ResearchRequirement::topic));

	public static final Codec<Cost> COST = Codec.STRING
		.validate(key -> knownKey(key, COST_CODECS.keySet(), "cost"))
		.dispatch("type", DefinitionCodecs::costKey, COST_CODECS::get);

	public static final Codec<Requirement> REQUIREMENT = Codec.STRING
		.validate(key -> knownKey(key, REQUIREMENT_CODECS.keySet(), "requirement"))
		.dispatch("type", DefinitionCodecs::requirementKey, REQUIREMENT_CODECS::get);

	public static final Codec<LevelDefinition> LEVEL = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("template").forGetter(LevelDefinition::template),
		Codec.STRING.listOf().optionalFieldOf("variants", List.of()).forGetter(LevelDefinition::variants),
		COST.listOf().optionalFieldOf("cost", List.of()).forGetter(LevelDefinition::cost),
		REQUIREMENT.listOf().optionalFieldOf("requires", List.of()).forGetter(LevelDefinition::requires),
		EFFECTS.optionalFieldOf("effects", Effects.NONE).forGetter(LevelDefinition::effects),
		Limits.aboveZero("strength").optionalFieldOf("strength").forGetter(LevelDefinition::strength)
	).apply(i, LevelDefinition::new));

	private static final Codec<BuildingDefinition.Waterside> WATERSIDE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.validate(value -> nonNegativeInt(value, "water_line")).fieldOf("water_line")
			.forGetter(BuildingDefinition.Waterside::waterLine),
		Codec.INT.validate(value -> nonNegativeInt(value, "depth")).fieldOf("depth")
			.forGetter(BuildingDefinition.Waterside::depth),
		Codec.INT.validate(value -> nonNegativeInt(value, "reach")).optionalFieldOf("reach", 0)
			.forGetter(BuildingDefinition.Waterside::reach)
	).apply(i, BuildingDefinition.Waterside::new));

	public static final Codec<BuildingDefinition> BUILDING = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(BuildingDefinition::id),
		Codec.STRING.fieldOf("category").forGetter(BuildingDefinition::category),
		LEVEL.listOf().validate(DefinitionCodecs::nonEmpty).fieldOf("levels").forGetter(BuildingDefinition::levels),
		Codec.INT.validate(value -> nonNegativeInt(value, "buffer")).optionalFieldOf("buffer", 0).forGetter(BuildingDefinition::buffer),
		WATERSIDE.optionalFieldOf("waterside").forGetter(BuildingDefinition::waterside),
		Codec.BOOL.optionalFieldOf("serves_soldiers", false).forGetter(BuildingDefinition::servesSoldiers)
	).apply(i, BuildingDefinition::new));

	private DefinitionCodecs() {
	}

	private static DataResult<Long> nonNegative(long amount) {
		return amount >= 0 ? DataResult.success(amount) : DataResult.error(() -> "amount must not be negative: " + amount);
	}

	private static DataResult<Integer> nonNegativeInt(int value, String field) {
		return value >= 0 ? DataResult.success(value) : DataResult.error(() -> field + " must not be negative: " + value);
	}

	private static DataResult<String> knownKey(String key, Set<String> known, String kind) {
		return known.contains(key) ? DataResult.success(key) : DataResult.error(() -> "unknown " + kind + " type: " + key);
	}

	private static <T> DataResult<List<T>> nonEmpty(List<T> list) {
		return list.isEmpty() ? DataResult.error(() -> "levels must not be empty") : DataResult.success(list);
	}

	private static String costKey(Cost cost) {
		return switch (cost) {
			case CoinsCost ignored -> COINS;
			case GoodsCost ignored -> GOODS;
		};
	}

	private static String requirementKey(Requirement requirement) {
		return switch (requirement) {
			case BuildingCountRequirement ignored -> BUILDING_COUNT;
			case ResearchRequirement ignored -> RESEARCH;
		};
	}
}
