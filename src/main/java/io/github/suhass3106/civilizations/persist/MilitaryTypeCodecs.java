package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.Garrison;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.FlightDeck;
import io.github.suhass3106.civilizations.sim.military.craft.Weight;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.OrderType;
import io.github.suhass3106.civilizations.sim.military.type.TargetKind;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Body;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Cost;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Crew;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Helm;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Mind;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Mount;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Part;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.SquadRule;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Supply;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Travel;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Upkeep;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MilitaryTypeCodecs {
	private static final Codec<Map<String, String>> TEXTS = Codec.unboundedMap(Codec.STRING, Codec.STRING);

	private static final Codec<Mount> MOUNT = RecordCodecBuilder.create(i -> i.group(
		Limits.aboveZero("health").fieldOf("health").forGetter(Mount::health),
		Limits.aboveZero("foot_speed").fieldOf("foot_speed").forGetter(Mount::footSpeed)
	).apply(i, Mount::new));

	private static final Codec<Weight> WEIGHT = Codec.stringResolver(Weight::id, Weight::named);

	private static final Codec<Travel> TRAVEL = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("kind").forGetter(Travel::kind),
		Limits.atLeastZero("speed").fieldOf("speed").forGetter(Travel::speed),
		Limits.atLeastZero("turn_radius").optionalFieldOf("turn_radius", 0.0).forGetter(Travel::turnRadius),
		Limits.atLeastZero("slope").optionalFieldOf("slope", 1.0).forGetter(Travel::slope),
		Limits.atLeastZero("water_depth").optionalFieldOf("water_depth", 0.0).forGetter(Travel::waterDepth),
		Limits.atLeastZero("minimum_speed").optionalFieldOf("minimum_speed", 0.0).forGetter(Travel::minimumSpeed),
		Limits.atLeastZero("acceleration").optionalFieldOf("acceleration", 0.0).forGetter(Travel::acceleration),
		Limits.atLeastZero("boost_speed").optionalFieldOf("boost_speed", 0.0).forGetter(Travel::boostSpeed),
		Limits.atLeastZero("agility").optionalFieldOf("agility", 1.0).forGetter(Travel::agility),
		MOUNT.optionalFieldOf("mount").forGetter(Travel::mount),
		WEIGHT.optionalFieldOf("weight", Weight.LIGHT).forGetter(Travel::weight)
	).apply(i, Travel::new));

	private static final Codec<Crew> CREW = RecordCodecBuilder.<Crew>create(i -> i.group(
		Codec.STRING.listOf().fieldOf("seats").forGetter(Crew::seats),
		Limits.atLeastOne("minimum").fieldOf("minimum").forGetter(Crew::minimum)
	).apply(i, Crew::new)).validate(crew -> crew.minimum() <= crew.seats().size() ? DataResult.success(crew)
		: DataResult.error(() -> "The minimum crew " + crew.minimum() + " is above the seats " + crew.seats()));

	private static final Codec<Part> PART = RecordCodecBuilder.create(i -> i.group(
		Limits.aboveZero("health").fieldOf("health").forGetter(Part::health),
		Limits.atLeastZero("armour_threshold").optionalFieldOf("armour_threshold", 0.0).forGetter(Part::armourThreshold),
		Limits.atLeastZero("armour").optionalFieldOf("armour", 0.0).forGetter(Part::armour),
		Codec.unboundedMap(Codec.STRING, Limits.atLeastZero("side")).optionalFieldOf("sides", Map.of())
			.forGetter(Part::sides)
	).apply(i, Part::new));

	private static final Codec<Upkeep> UPKEEP = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Limits.atLeastOne("goods")).optionalFieldOf("goods", Map.of())
			.forGetter(Upkeep::goods),
		Limits.wholeAtLeastZero("crowns").optionalFieldOf("crowns", 0).forGetter(Upkeep::crowns)
	).apply(i, Upkeep::new));

	private static final Codec<Supply> SUPPLY = RecordCodecBuilder.create(i -> i.group(
		Limits.atLeastZero("food_per_day").optionalFieldOf("food_per_day", 0.0).forGetter(Supply::foodPerDay),
		Limits.atLeastZero("ammunition_per_day").optionalFieldOf("ammunition_per_day", 0.0)
			.forGetter(Supply::ammunitionPerDay),
		Limits.atLeastZero("fuel_per_block").optionalFieldOf("fuel_per_block", 0.0).forGetter(Supply::fuelPerBlock),
		Codec.STRING.optionalFieldOf("fuel", "").forGetter(Supply::fuel),
		Limits.atLeastZero("tank").optionalFieldOf("tank", 0.0).forGetter(Supply::tank)
	).apply(i, Supply::new));

	private static final Codec<Cost> COST = RecordCodecBuilder.create(i -> i.group(
		Codec.unboundedMap(Codec.STRING, Limits.atLeastOne("goods")).optionalFieldOf("goods", Map.of())
			.forGetter(Cost::goods),
		Limits.wholeAtLeastZero("labour").optionalFieldOf("labour", 0).forGetter(Cost::labour),
		Codec.STRING.fieldOf("made_in").forGetter(Cost::madeIn),
		UPKEEP.optionalFieldOf("upkeep", Upkeep.NONE).forGetter(Cost::upkeep)
	).apply(i, Cost::new));

	private static final Codec<SquadRule> SQUAD = RecordCodecBuilder.<SquadRule>create(i -> i.group(
		Limits.atLeastOne("minimum").fieldOf("minimum").forGetter(SquadRule::minimum),
		Limits.atLeastOne("maximum").fieldOf("maximum").forGetter(SquadRule::maximum),
		Codec.STRING.listOf().fieldOf("orders").forGetter(SquadRule::orderSet)
	).apply(i, SquadRule::new)).validate(rule -> rule.minimum() <= rule.maximum() && rule.maximum() <= Squad.MAX_SOLDIERS
		? DataResult.success(rule)
		: DataResult.error(() -> "Squad size " + rule.minimum() + " to " + rule.maximum() + " is not possible"));

	private static final Codec<Mind> MIND = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("behaviour").forGetter(Mind::behaviour),
		Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("parameters", Map.of()).forGetter(Mind::parameters),
		Limits.oneOf(HelpRequest.Target.class).listOf().<Set<HelpRequest.Target>>xmap(Set::copyOf, List::copyOf)
			.optionalFieldOf("answers", Set.of()).forGetter(Mind::answers)
	).apply(i, Mind::new));

	private static final Codec<Helm> HELM = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.optionalFieldOf("ahead", 0.0).forGetter(Helm::ahead),
		Codec.DOUBLE.optionalFieldOf("right", 0.0).forGetter(Helm::right),
		Limits.atLeastZero("height").fieldOf("height").forGetter(Helm::height)
	).apply(i, Helm::new));


	private static final Codec<DeckSpot> DECK_SPOT = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.fieldOf("along").forGetter(DeckSpot::along),
		Codec.DOUBLE.fieldOf("across").forGetter(DeckSpot::across)
	).apply(i, DeckSpot::new));

	private static final Codec<FlightDeck> FLIGHT_DECK = RecordCodecBuilder.create(i -> i.group(
		Limits.atLeastZero("height").fieldOf("height").forGetter(FlightDeck::height),
		Limits.aboveZero("width").fieldOf("width").forGetter(FlightDeck::width),
		Limits.atLeastZero("catapult").optionalFieldOf("catapult", 24.0).forGetter(FlightDeck::catapult),
		Limits.atLeastZero("cable").optionalFieldOf("cable", 24.0).forGetter(FlightDeck::cable),
		DECK_SPOT.listOf().optionalFieldOf("places", List.of()).forGetter(FlightDeck::places)
	).apply(i, FlightDeck::new));

	private static final Codec<Body> BODY =RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("kind").forGetter(Body::kind),
		Codec.STRING.optionalFieldOf("model", "").forGetter(Body::model),
		Limits.aboveZero("width").fieldOf("width").forGetter(Body::width),
		Limits.aboveZero("height").fieldOf("height").forGetter(Body::height),
		Codec.STRING.optionalFieldOf("icon", "").forGetter(Body::icon),
		Limits.atLeastZero("length").optionalFieldOf("length", 0.0).forGetter(Body::length),
		Limits.atLeastZero("seat_height").optionalFieldOf("seat_height", 0.0).forGetter(Body::seatHeight),
		HELM.optionalFieldOf("helm").forGetter(Body::helm),
		Codec.BOOL.optionalFieldOf("turret", false).forGetter(Body::turret),
		FLIGHT_DECK.optionalFieldOf("deck").forGetter(Body::deck)
	).apply(i, Body::new));

	public static final Codec<UnitType> UNIT = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(UnitType::id),
		Codec.STRING.fieldOf("family").forGetter(UnitType::family),
		Codec.STRING.fieldOf("era").forGetter(UnitType::era),
		Limits.oneOf(Domain.class).fieldOf("domain").forGetter(UnitType::domain),
		TRAVEL.fieldOf("movement").forGetter(UnitType::movement),
		CREW.optionalFieldOf("crew", Crew.NONE).forGetter(UnitType::crew),
		Limits.aboveZero("health").fieldOf("health").forGetter(UnitType::health),
		TEXTS.optionalFieldOf("equipment", Map.of()).forGetter(UnitType::equipment),
		Codec.unboundedMap(Codec.STRING, PART).optionalFieldOf("parts", Map.of()).forGetter(UnitType::parts),
		Codec.STRING.listOf().optionalFieldOf("weapons", List.of()).forGetter(UnitType::weapons),
		SUPPLY.optionalFieldOf("supply", Supply.NONE).forGetter(UnitType::supply),
		COST.fieldOf("cost").forGetter(UnitType::cost),
		SQUAD.fieldOf("squad").forGetter(UnitType::squad),
		MIND.fieldOf("ai").forGetter(UnitType::ai),
		BODY.fieldOf("body").forGetter(UnitType::body),
		Limits.between("counts_as", 0.25, 1000).optionalFieldOf("counts_as", 1.0).forGetter(UnitType::countsAs)
	).apply(i, UnitType::new));

	public static final Codec<OrderType> ORDER = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(OrderType::id),
		Codec.STRING.fieldOf("kind").forGetter(OrderType::kind),
		Limits.oneOf(TargetKind.class).listOf().<Set<TargetKind>>xmap(Set::copyOf, List::copyOf).fieldOf("targets")
			.forGetter(OrderType::targets)
	).apply(i, OrderType::new));

	private static final Codec<Garrison.Units> GARRISON = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("close").forGetter(Garrison.Units::close),
		Codec.STRING.fieldOf("ranged").forGetter(Garrison.Units::ranged)
	).apply(i, Garrison.Units::new));

	public static final Codec<EraType> ERA = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(EraType::id),
		Limits.atLeastOne("order").fieldOf("order").forGetter(EraType::order),
		Codec.STRING.fieldOf("theme").forGetter(EraType::theme),
		Codec.STRING.fieldOf("command_tool").forGetter(EraType::commandTool),
		Limits.atLeastOne("command_range").fieldOf("command_range").forGetter(EraType::commandRange),
		GARRISON.optionalFieldOf("garrison", EraType.NO_GARRISON).forGetter(EraType::garrison),
		Limits.atLeastZero("messenger_speed").optionalFieldOf("messenger_speed", EraType.AT_ONCE).forGetter(EraType::messengerSpeed),
		Codec.STRING.optionalFieldOf("clothes", "").forGetter(EraType::clothes)
	).apply(i, EraType::new));

	private MilitaryTypeCodecs() {
	}
}
