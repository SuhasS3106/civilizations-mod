package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Training;
import io.github.suhass3106.civilizations.sim.military.UnitUpgrade;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.tactic.Appeal;
import io.github.suhass3106.civilizations.sim.military.tactic.BattlePlan;
import io.github.suhass3106.civilizations.sim.military.tactic.Condition;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.tactic.PlanPhase;
import io.github.suhass3106.civilizations.sim.military.tactic.PlanProgress;
import io.github.suhass3106.civilizations.sim.military.tactic.Strategy;
import io.github.suhass3106.civilizations.sim.military.tactic.StrategyStep;
import io.github.suhass3106.civilizations.sim.military.tactic.Tactic;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Map;

public final class ArmyLifeCodecs {
	static final Codec<Integer> NUMBER = Codec.STRING.comapFlatMap(ArmyLifeCodecs::number, String::valueOf);

	private static DataResult<Integer> number(String text) {
		try {
			return DataResult.success(Integer.valueOf(text));
		} catch (NumberFormatException e) {
			return DataResult.error(() -> "Not a number: " + text);
		}
	}

	static final Codec<SoldierId> SOLDIER_ID = Codec.INT.listOf().comapFlatMap(
		list -> list.size() == 2 ? DataResult.success(new SoldierId(list.get(0), list.get(1)))
			: DataResult.error(() -> "A soldier id has two numbers: " + list),
		id -> List.of(id.villageId(), id.citizenId()));

	static final Codec<UnitUpgrade> UPGRADE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("squad").forGetter(UnitUpgrade::squadId),
		Codec.STRING.fieldOf("unit").forGetter(UnitUpgrade::unitId),
		SOLDIER_ID.listOf().fieldOf("soldiers").forGetter(UnitUpgrade::soldiers),
		Codec.LONG.fieldOf("ticks_left").forGetter(UnitUpgrade::ticksLeft)
	).apply(i, UnitUpgrade::new));

	static final Codec<Map<Integer, WarChest>> CHESTS =Codec.unboundedMap(NUMBER,
		RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.optionalFieldOf("balance", 0L).forGetter(WarChest::balance),
			Limits.between("share", 0, 1).optionalFieldOf("share", WarChest.FIRST_SHARE).forGetter(WarChest::share)
		).apply(i, WarChest::new)));

	static final Codec<Training> TRAINING = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Training::id),
		Codec.INT.fieldOf("village").forGetter(Training::villageId),
		Codec.STRING.fieldOf("unit").forGetter(Training::unitId),
		Codec.INT.listOf().fieldOf("citizens").forGetter(Training::citizens),
		Codec.INT.fieldOf("days_left").forGetter(Training::daysLeft)
	).apply(i, Training::new));

	static Codec<March> march(Codec<Vec3d> place) {
		Codec<March.Ride> ride = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("from").forGetter(March.Ride::from),
			Codec.INT.fieldOf("to").forGetter(March.Ride::to),
			place.fieldOf("goal").forGetter(March.Ride::goal),
			Codec.INT.fieldOf("delivered").forGetter(March.Ride::delivered),
			Codec.INT.fieldOf("vehicles").forGetter(March.Ride::vehicles)
		).apply(i, March.Ride::new));
		Codec<March.Leg> leg = RecordCodecBuilder.create(i -> i.group(
			place.fieldOf("to").forGetter(March.Leg::to),
			Limits.aboveZero("speed").fieldOf("speed").forGetter(March.Leg::speed),
			Limits.oneOf(March.Way.class).optionalFieldOf("way", March.Way.LAND).forGetter(March.Leg::way),
			Codec.INT.optionalFieldOf("portal_link", March.NO_PORTAL).forGetter(March.Leg::portalLinkId)
		).apply(i, March.Leg::new));
		return RecordCodecBuilder.create(i -> i.group(
			place.fieldOf("start").forGetter(March::start),
			leg.listOf().fieldOf("legs").forGetter(March::legs),
			Limits.atLeastZero("done").fieldOf("done").forGetter(March::done),
			ride.optionalFieldOf("ride").forGetter(March::ride)
		).apply(i, March::new));
	}

	static Codec<Landing> landing(Codec<Vec3d> place) {
		Codec<Landing.Beach> beach = RecordCodecBuilder.create(i -> i.group(
			place.fieldOf("ship").forGetter(Landing.Beach::ship),
			place.fieldOf("shore").forGetter(Landing.Beach::shore),
			Codec.DOUBLE.optionalFieldOf("score", 0.0).forGetter(Landing.Beach::score),
			place.listOf().fieldOf("route").forGetter(Landing.Beach::route)
		).apply(i, Landing.Beach::new));
		return RecordCodecBuilder.<Landing>create(i -> i.group(
			Codec.INT.fieldOf("village").forGetter(Landing::villageId),
			Limits.oneOf(Landing.Phase.class).fieldOf("phase").forGetter(Landing::phase),
			Codec.LONG.fieldOf("since").forGetter(Landing::sinceTick),
			march(place).fieldOf("walk").forGetter(Landing::walk),
			place.fieldOf("deck").forGetter(Landing::deck),
			beach.listOf(1, Landing.MOST_BEACHES).fieldOf("beaches").forGetter(Landing::beaches),
			Codec.intRange(0, Landing.MOST_BEACHES - 1).fieldOf("current").forGetter(Landing::current)
		).apply(i, Landing::new)).validate(landing -> landing.current() < landing.beaches().size()
			? DataResult.success(landing) : DataResult.error(() -> "A landing has no beach " + landing.current()));
	}

	private static final Codec<PlanProgress> PROGRESS = RecordCodecBuilder.create(i -> i.group(
		Limits.wholeAtLeastZero("phase").fieldOf("phase").forGetter(PlanProgress::phase),
		Codec.LONG.fieldOf("since").forGetter(PlanProgress::sinceTick),
		Codec.BOOL.optionalFieldOf("failed", false).forGetter(PlanProgress::failed)
	).apply(i, PlanProgress::new));

	static Codec<Tactic> tactic(Codec<Vec3d> place) {
		Codec<Tactic.Part> part = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("group").forGetter(Tactic.Part::group),
			Limits.wholeAtLeastZero("step").fieldOf("step").forGetter(Tactic.Part::step),
			Codec.LONG.fieldOf("since").forGetter(Tactic.Part::sinceTick),
			place.fieldOf("start").forGetter(Tactic.Part::start)
		).apply(i, Tactic.Part::new));
		return RecordCodecBuilder.create(i -> i.group(
			Codec.LONG.fieldOf("start_tick").forGetter(Tactic::startTick),
			Codec.unboundedMap(NUMBER, part).fieldOf("parts").forGetter(Tactic::parts),
			Codec.DOUBLE.optionalFieldOf("chance", Tactic.OF_A_PLAYER).forGetter(Tactic::chance),
			PROGRESS.optionalFieldOf("plan").forGetter(Tactic::progress)
		).apply(i, Tactic::new));
	}

	private static final Codec<Condition> CONDITION = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("kind").forGetter(Condition::kind),
		Codec.DOUBLE.optionalFieldOf("value", 0.0).forGetter(Condition::value)
	).apply(i, Condition::new));

	private static final Codec<StrategyStep> STRATEGY_STEP = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("group").forGetter(StrategyStep::group),
		Codec.STRING.fieldOf("action").forGetter(StrategyStep::action),
		CONDITION.optionalFieldOf("until", Condition.FOREVER).forGetter(StrategyStep::until)
	).apply(i, StrategyStep::new));

	private static final Codec<Appeal> APPEAL = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.optionalFieldOf("aggressive", 0.0).forGetter(Appeal::aggressive),
		Codec.DOUBLE.optionalFieldOf("trader", 0.0).forGetter(Appeal::trader),
		Codec.DOUBLE.optionalFieldOf("defensive", 0.0).forGetter(Appeal::defensive),
		Codec.DOUBLE.optionalFieldOf("shooters", 0.0).forGetter(Appeal::shooters),
		Codec.DOUBLE.optionalFieldOf("stronger", 0.0).forGetter(Appeal::stronger),
		Codec.DOUBLE.optionalFieldOf("weaker", 0.0).forGetter(Appeal::weaker),
		Codec.BOOL.optionalFieldOf("waits", false).forGetter(Appeal::waits)
	).apply(i, Appeal::new));

	private static final Codec<PlanPhase> PHASE = RecordCodecBuilder.<PlanPhase>create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(PlanPhase::id),
		Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("tasks").forGetter(PlanPhase::tasksByCapability),
		CONDITION.listOf().optionalFieldOf("done", List.of()).forGetter(PlanPhase::done),
		CONDITION.listOf().optionalFieldOf("failed", List.of()).forGetter(PlanPhase::failed),
		Limits.atLeastOne("maximum_ticks").fieldOf("maximum_ticks").forGetter(PlanPhase::maximumTicks)
	).apply(i, PlanPhase::new)).validate(phase -> phase.problem()
		.map(problem -> DataResult.<PlanPhase>error(() -> problem)).orElseGet(() -> DataResult.success(phase)));

	public static final Codec<Strategy> STRATEGY = RecordCodecBuilder.<Strategy>create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(Strategy::id),
		Codec.STRING.optionalFieldOf("topic", Strategy.NO_TOPIC).forGetter(Strategy::topic),
		STRATEGY_STEP.listOf(1, 32).optionalFieldOf("steps", List.of()).forGetter(Strategy::steps),
		APPEAL.optionalFieldOf("appeal", Appeal.NONE).forGetter(Strategy::appeal),
		PHASE.listOf().xmap(BattlePlan::new, BattlePlan::phases).optionalFieldOf("phases", BattlePlan.NONE)
			.forGetter(Strategy::plan)
	).apply(i, Strategy::new)).validate(strategy -> strategy.steps().isEmpty() == strategy.plan().isEmpty()
		? DataResult.error(() -> "The strategy " + strategy.id() + " needs steps or phases, and not the two")
		: DataResult.success(strategy));

	private ArmyLifeCodecs() {
	}
}
