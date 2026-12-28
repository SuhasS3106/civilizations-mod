package io.github.suhass3106.civilizations.persist;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.MilitaryState;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Order.Fire;
import io.github.suhass3106.civilizations.sim.military.Order.Giver;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.battle.Ground;
import io.github.suhass3106.civilizations.sim.military.battle.Reach;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCare;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.tactic.HelpRequest;
import io.github.suhass3106.civilizations.sim.military.type.TargetKind;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

public final class MilitaryCodecs {
	private static final Codec<Vec3d> PLACE = RailCodecs.VEC3D;

	private static final Codec<SoldierId> SOLDIER_ID = ArmyLifeCodecs.SOLDIER_ID;

	public static final Codec<Message> MESSAGE = NewsCodecs.message(PLACE, SOLDIER_ID);

	private static final Codec<Soldier> SOLDIER = RecordCodecBuilder.create(i -> i.group(
		SOLDIER_ID.fieldOf("id").forGetter(s -> s.id),
		Codec.STRING.fieldOf("unit").forGetter(s -> s.unitId),
		Limits.between("health", 0, 1).optionalFieldOf("health", 1.0).forGetter(s -> s.healthPart),
		PLACE.optionalFieldOf("position", Vec3d.ZERO).forGetter(s -> s.position),
		Limits.atLeastZero("experience").optionalFieldOf("experience", 0.0).forGetter(s -> s.experience),
		Limits.oneOf(SoldierState.class).optionalFieldOf("state", SoldierState.READY).forGetter(s -> s.state),
		Codec.INT.optionalFieldOf("ammunition", 0).forGetter(s -> s.ammunition),
		Codec.INT.optionalFieldOf("protection_ticks", 0).forGetter(s -> s.protectionTicks),
		Codec.DOUBLE.optionalFieldOf("last_damage", 0.0).forGetter(s -> s.lastDamage),
		Codec.INT.optionalFieldOf("attack_cooldown", 0).forGetter(s -> s.attackCooldown),
		Limits.between("horse_health", 0, 1).optionalFieldOf("horse_health", 1.0).forGetter(s -> s.horseHealthPart)
	).apply(i, (id, unit, health, position, experience, state, ammunition, protectionTicks, lastDamage, attackCooldown,
			horseHealth) -> {
		Soldier s = new Soldier(id, unit);
		s.healthPart = health;
		s.position = position;
		s.experience = experience;
		s.state = state;
		s.ammunition = ammunition;
		s.protectionTicks = protectionTicks;
		s.lastDamage = lastDamage;
		s.attackCooldown = attackCooldown;
		s.horseHealthPart = horseHealth;
		return s;
	}));

	private static final Codec<OrderTarget> TARGET = Limits.oneOf(TargetKind.class)
		.dispatch("kind", TargetKind::of, MilitaryCodecs::target);

	private static MapCodec<? extends OrderTarget> target(TargetKind kind) {
		return switch (kind) {
			case PLACE -> PLACE.fieldOf("position").xmap(OrderTarget.Place::new, OrderTarget.Place::position);
			case AREA -> RecordCodecBuilder.<OrderTarget.Area>mapCodec(i -> i.group(
				PLACE.fieldOf("centre").forGetter(OrderTarget.Area::centre),
				Limits.aboveZero("radius").fieldOf("radius").forGetter(OrderTarget.Area::radius)
			).apply(i, OrderTarget.Area::new));
			case SQUAD -> Codec.INT.fieldOf("squad").xmap(OrderTarget.SquadTarget::new, OrderTarget.SquadTarget::squadId);
			case CRAFT -> Codec.INT.fieldOf("craft").xmap(OrderTarget.CraftTarget::new, OrderTarget.CraftTarget::craftId);
			case SETTLEMENT -> Codec.INT.fieldOf("village").xmap(OrderTarget.Settlement::new,
				OrderTarget.Settlement::villageId);
			case STRUCTURE -> RecordCodecBuilder.<OrderTarget.Structure>mapCodec(i -> i.group(
				Codec.INT.fieldOf("village").forGetter(OrderTarget.Structure::villageId),
				Codec.INT.fieldOf("building").forGetter(OrderTarget.Structure::buildingId)
			).apply(i, OrderTarget.Structure::new));
			case ROUTE -> PLACE.listOf().fieldOf("points").xmap(OrderTarget.Route::new, OrderTarget.Route::points);
			case PLAYER -> StateCodecs.PLAYER.fieldOf("player").xmap(OrderTarget.PlayerTarget::new,
				OrderTarget.PlayerTarget::player);
		};
	}

	private static final Codec<Order.Limits> ORDER_LIMITS = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.fieldOf("retreat_morale").forGetter(Order.Limits::retreatMorale),
		Codec.DOUBLE.fieldOf("minimum_fuel").forGetter(Order.Limits::minimumFuel),
		Limits.oneOf(Fire.class).fieldOf("fire").forGetter(Order.Limits::fire)
	).apply(i, Order.Limits::new));

	private static final Codec<Giver> GIVER = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(Giver::kingdomId),
		StateCodecs.PLAYER.optionalFieldOf("player").forGetter(Giver::player),
		Limits.oneOf(Role.class).fieldOf("role").forGetter(Giver::role)
	).apply(i, Giver::new));

	private static final Codec<Order> ORDER = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("type").forGetter(Order::type),
		TARGET.fieldOf("target").forGetter(Order::target),
		Codec.STRING.optionalFieldOf("formation", Order.NO_FORMATION).forGetter(Order::formation),
		ORDER_LIMITS.optionalFieldOf("limits", Order.Limits.NORMAL).forGetter(Order::limits),
		GIVER.optionalFieldOf("giver", Giver.NOBODY).forGetter(Order::giver),
		Codec.LONG.optionalFieldOf("tick", 0L).forGetter(Order::tick)
	).apply(i, Order::new));

	private static final Codec<SquadReport> REPORT = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(SquadReport.State.class).fieldOf("state").forGetter(SquadReport::state),
		Codec.STRING.optionalFieldOf("reason", "").forGetter(SquadReport::reason)
	).apply(i, SquadReport::new));

	private static final Codec<Suppression> SUPPRESSION = RecordCodecBuilder.create(i -> i.group(
		Limits.between("level", 0, Suppression.FULL).fieldOf("level").forGetter(Suppression::level),
		Codec.LONG.fieldOf("tick").forGetter(Suppression::tick)
	).apply(i, Suppression::new));

	private static final Codec<Squad> SQUAD =RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(s -> s.id),
		Codec.STRING.fieldOf("unit").forGetter(s -> s.unitId),
		SOLDIER.listOf().optionalFieldOf("members", List.of()).forGetter(s -> s.members),
		Codec.INT.listOf().optionalFieldOf("crafts", List.of()).forGetter(s -> s.crafts),
		SOLDIER_ID.optionalFieldOf("leader").forGetter(s -> Optional.ofNullable(s.leader)),
		ORDER.fieldOf("order").forGetter(s -> s.order),
		REPORT.optionalFieldOf("report", SquadReport.IN_POSITION).forGetter(s -> s.report),
		Limits.between("morale", 0, Squad.FULL_MORALE).optionalFieldOf("morale", Squad.FULL_MORALE)
			.forGetter(s -> s.morale),
		Limits.atLeastZero("fatigue").optionalFieldOf("fatigue", 0.0).forGetter(s -> s.fatigue),
		Codec.STRING.optionalFieldOf("formation", Order.NO_FORMATION).forGetter(s -> s.formation),
		Codec.BOOL.optionalFieldOf("strict", false).forGetter(s -> s.strict),
		Codec.BOOL.optionalFieldOf("inactive", false).forGetter(s -> s.inactive),
		Limits.wholeAtLeastZero("unpaid_days").optionalFieldOf("unpaid_days", 0).forGetter(s -> s.unpaidDays),
		SUPPRESSION.optionalFieldOf("suppression", Suppression.NONE).forGetter(s -> s.suppression),
		CraftCodecs.FALL.optionalFieldOf("fall").forGetter(s -> Optional.ofNullable(s.fall))
	).apply(i, (id, unit, members, crafts, leader, order, report, morale, fatigue, formation, strict, inactive,
			unpaidDays, suppression, fall) -> {
		Squad s = new Squad(id, unit, order);
		s.members.addAll(members);
		s.crafts.addAll(crafts);
		s.leader = leader.orElse(null);
		s.report = report;
		s.morale = morale;
		s.fatigue = fatigue;
		s.formation = formation;
		s.strict = strict;
		s.inactive = inactive;
		s.unpaidDays = unpaidDays;
		s.suppression = suppression;
		s.fall = fall.orElse(null);
		return s;
	}));

	private static final Codec<Army> ARMY = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(a -> a.id),
		Codec.INT.fieldOf("kingdom").forGetter(a -> a.kingdomId),
		Codec.STRING.fieldOf("name").forGetter(a -> a.name),
		Codec.INT.optionalFieldOf("home").forGetter(a -> Optional.ofNullable(a.homeVillageId)),
		SOLDIER_ID.optionalFieldOf("general").forGetter(a -> Optional.ofNullable(a.general)),
		SQUAD.listOf().optionalFieldOf("squads", List.of()).forGetter(a -> a.squads),
		Codec.STRING.optionalFieldOf("strategy", Army.NO_STRATEGY).forGetter(a -> a.strategyId),
		Limits.atLeastZero("supply_days").optionalFieldOf("supply_days", 1.0).forGetter(a -> a.supplyDays),
		Codec.BOOL.optionalFieldOf("garrison", false).forGetter(a -> a.garrison),
		Codec.LONG.optionalFieldOf("hungry_ticks", 0L).forGetter(a -> a.hungryTicks),
		Codec.LONG.optionalFieldOf("nether_wait_ticks", 0L).forGetter(a -> a.netherWaitTicks),
		ArmyLifeCodecs.march(PLACE).optionalFieldOf("march").forGetter(a -> Optional.ofNullable(a.march)),
		ArmyLifeCodecs.tactic(PLACE).optionalFieldOf("tactic").forGetter(a -> Optional.ofNullable(a.tactic)),
		ArmyLifeCodecs.landing(PLACE).optionalFieldOf("landing").forGetter(a -> Optional.ofNullable(a.landing))
	).apply(i, (id, kingdom, name, home, general, squads, strategy, supplyDays, garrison, hungryTicks,
			netherWaitTicks, march, tactic, landing) -> {
		Army a = new Army(id, kingdom, name);
		a.homeVillageId = home.orElse(null);
		a.general = general.orElse(null);
		a.squads.addAll(squads);
		a.strategyId = strategy;
		a.garrison = garrison;
		a.supplyDays = supplyDays;
		a.hungryTicks = hungryTicks;
		a.netherWaitTicks = netherWaitTicks;
		a.march = march.orElse(null);
		a.tactic = tactic.orElse(null);
		a.landing = landing.orElse(null);
		return a;
	}));

	private static final Codec<CraftMotion> MOTION = RecordCodecBuilder.create(i -> i.group(
		PLACE.fieldOf("position").forGetter(CraftMotion::position),
		Codec.DOUBLE.optionalFieldOf("yaw", 0.0).forGetter(CraftMotion::yaw),
		Codec.DOUBLE.optionalFieldOf("pitch", 0.0).forGetter(CraftMotion::pitch),
		Codec.DOUBLE.optionalFieldOf("roll", 0.0).forGetter(CraftMotion::roll),
		Codec.DOUBLE.optionalFieldOf("speed", 0.0).forGetter(CraftMotion::speed)
	).apply(i, CraftMotion::new));

	private static final Codec<DeckSpot> DECK_SPOT = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.fieldOf("along").forGetter(DeckSpot::along),
		Codec.DOUBLE.fieldOf("across").forGetter(DeckSpot::across)
	).apply(i, DeckSpot::new));

	private record CraftExtra(long seenUntil, int charge, Optional<Vec3d> startPlace, Optional<Integer> homeShipId,
			Optional<DeckSpot> deckPlace, boolean stowed) {
	}

	private static final MapCodec<CraftExtra> CRAFT_EXTRA = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.LONG.optionalFieldOf("seen_until", 0L).forGetter(CraftExtra::seenUntil),
		Codec.INT.optionalFieldOf("charge", DroneLink.FULL).forGetter(CraftExtra::charge),
		PLACE.optionalFieldOf("start_place").forGetter(CraftExtra::startPlace),
		Codec.INT.optionalFieldOf("home_ship").forGetter(CraftExtra::homeShipId),
		DECK_SPOT.optionalFieldOf("deck_place").forGetter(CraftExtra::deckPlace),
		Codec.BOOL.optionalFieldOf("stowed", false).forGetter(CraftExtra::stowed)
	).apply(i, CraftExtra::new));

	private static final Codec<Craft> CRAFT = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(c -> c.id),
		Codec.STRING.optionalFieldOf("name", "").forGetter(c -> c.name),
		Codec.STRING.fieldOf("type").forGetter(c -> c.typeId),
		Codec.INT.fieldOf("kingdom").forGetter(c -> c.kingdomId),
		MOTION.fieldOf("motion").forGetter(c -> c.motion),
		Codec.unboundedMap(Codec.STRING, Limits.between("part health", 0, 1)).optionalFieldOf("parts", Map.of())
			.forGetter(c -> c.partHealth),
		Limits.atLeastZero("fuel").optionalFieldOf("fuel", 0.0).forGetter(c -> c.fuel),
		Codec.INT.optionalFieldOf("light_ammunition", 0).forGetter(c -> c.lightAmmunition),
		Codec.INT.optionalFieldOf("heavy_ammunition", 0).forGetter(c -> c.heavyAmmunition),
		Codec.unboundedMap(Codec.STRING, SOLDIER_ID).optionalFieldOf("crew", Map.of()).forGetter(c -> c.crew),
		Codec.INT.optionalFieldOf("home").forGetter(c -> Optional.ofNullable(c.homeVillageId)),
		CraftCodecs.CARE.optionalFieldOf("care", CraftCare.NEW).forGetter(c -> c.care),
		CraftCodecs.CAPTURE.optionalFieldOf("capture").forGetter(c -> Optional.ofNullable(c.capture)),
		Codec.INT.optionalFieldOf("post").forGetter(c -> Optional.ofNullable(c.postId)),
		CraftCodecs.MISSION.optionalFieldOf("mission").forGetter(c -> Optional.ofNullable(c.mission)),
		CRAFT_EXTRA.forGetter(c -> new CraftExtra(c.seenUntil, c.charge, Optional.ofNullable(c.startPlace), Optional.ofNullable(c.homeShipId), Optional.ofNullable(c.deckPlace), c.stowed))
	).apply(i, (id, name, type, kingdom, motion, parts, fuel, light, heavy, crew, home, care, capture, post, mission,
			extra) -> {
		Craft c = new Craft(id, name, type, kingdom, motion);
		c.partHealth.putAll(parts);
		c.fuel = fuel;
		c.lightAmmunition = light;
		c.heavyAmmunition = heavy;
		c.crew.putAll(crew);
		c.homeVillageId = home.orElse(null);
		c.care = care;
		c.capture = capture.orElse(null);
		c.postId = post.orElse(null);
		c.mission = mission.orElse(null);
		c.seenUntil = extra.seenUntil();
		c.charge = extra.charge();
		c.startPlace = extra.startPlace().orElse(null);
		c.homeShipId = extra.homeShipId().orElse(null);
		c.deckPlace = extra.deckPlace().orElse(null);
		c.stowed = extra.stowed();
		return c;
	}));

	private static final Codec<BattleSide> SIDE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.listOf().fieldOf("armies").forGetter(BattleSide::armyIds),
		Codec.INT.listOf().optionalFieldOf("reserve", List.of()).forGetter(BattleSide::reserveSquadIds)
	).apply(i, BattleSide::new));

	private record Losses(List<SoldierId> dead, List<SoldierId> missing, long quietSteps, long lastHurtTick) {
	}

	private static final MapCodec<Losses> LOSSES = RecordCodecBuilder.mapCodec(i -> i.group(
		SOLDIER_ID.listOf().optionalFieldOf("dead", List.of()).forGetter(Losses::dead),
		SOLDIER_ID.listOf().optionalFieldOf("missing", List.of()).forGetter(Losses::missing),
		Codec.LONG.optionalFieldOf("quiet_steps", 0L).forGetter(Losses::quietSteps),
		Codec.LONG.optionalFieldOf("last_hurt_tick", Battle.NEVER).forGetter(Losses::lastHurtTick)
	).apply(i, Losses::new));

	private static final Codec<HelpRequest> REQUEST = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(HelpRequest::id),
		Codec.INT.fieldOf("squad").forGetter(HelpRequest::squadId),
		PLACE.fieldOf("place").forGetter(HelpRequest::place),
		Limits.oneOf(HelpRequest.Target.class).fieldOf("target").forGetter(HelpRequest::target),
		Codec.LONG.fieldOf("tick").forGetter(HelpRequest::tick),
		Codec.INT.optionalFieldOf("answered_by").forGetter(r -> r.answeredBy().stream().boxed().findFirst())
	).apply(i, (id, squad, place, target, tick, helper) -> new HelpRequest(id, squad, place, target, tick,
		helper.map(OptionalInt::of).orElseGet(OptionalInt::empty))));

	private static final Codec<Battle> BATTLE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(b -> b.id),
		SIDE.fieldOf("first").forGetter(b -> b.sides.get(0)),
		SIDE.fieldOf("second").forGetter(b -> b.sides.get(1)),
		PLACE.fieldOf("place").forGetter(b -> b.place),
		Codec.LONG.fieldOf("start_step").forGetter(b -> b.startStep),
		Codec.LONG.fieldOf("seed").forGetter(b -> b.seed),
		Codec.BOOL.optionalFieldOf("near", false).forGetter(b -> b.near),
		Codec.LONG.fieldOf("done_step").forGetter(b -> b.doneStep),
		Limits.oneOf(Ground.class).optionalFieldOf("ground", Ground.OPEN).forGetter(b -> b.ground),
		Limits.atLeastZero("front_width").optionalFieldOf("front_width", Reach.NO_LIMIT).forGetter(b -> b.frontWidth),
		Limits.atLeastZero("gap").optionalFieldOf("gap", 0.0).forGetter(b -> b.gap),
		Limits.atLeastZero("closing_speed").optionalFieldOf("closing_speed", 0.0).forGetter(b -> b.closingSpeed),
		LOSSES.forGetter(b -> new Losses(b.dead, b.missing, b.quietSteps, b.lastHurtTick)),
		Codec.LONG.optionalFieldOf("placed_step", Battle.NEVER).forGetter(b -> b.placedStep),
		Codec.INT.listOf().optionalFieldOf("known_to", List.of()).forGetter(b -> List.copyOf(b.knownTo)),
		REQUEST.listOf().optionalFieldOf("requests", List.of()).forGetter(b -> b.requests)
	).apply(i, (id, first, second, place, startStep, seed, near, doneStep, ground, frontWidth, gap, closingSpeed, losses,
			placedStep, knownTo, requests) -> {
		Battle b = new Battle(id, first, second, place, startStep, seed);
		b.near = near;
		b.doneStep = doneStep;
		b.ground = ground;
		b.frontWidth = frontWidth;
		b.gap = gap;
		b.closingSpeed = closingSpeed;
		b.placedStep = placedStep;
		b.knownTo.addAll(knownTo);
		b.dead.addAll(losses.dead());
		b.missing.addAll(losses.missing());
		b.quietSteps = losses.quietSteps();
		b.lastHurtTick = losses.lastHurtTick() == Battle.NEVER ? startStep * 20L : losses.lastHurtTick();
		b.requests.addAll(requests);
		return b;
	}));

	private static final Codec<Map<Integer, Integer>> SCORE = Codec.unboundedMap(ArmyLifeCodecs.NUMBER, Codec.INT);

	private static final Codec<War> WAR = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(w -> w.id),
		Codec.INT.listOf().fieldOf("attackers").forGetter(w -> List.copyOf(w.attackers)),
		Codec.INT.listOf().fieldOf("defenders").forGetter(w -> List.copyOf(w.defenders)),
		Codec.STRING.optionalFieldOf("reason", "").forGetter(w -> w.reason),
		Codec.LONG.optionalFieldOf("start_tick", 0L).forGetter(w -> w.startTick),
		SCORE.optionalFieldOf("score", Map.of()).forGetter(w -> w.score),
		Codec.INT.listOf().optionalFieldOf("occupied", List.of()).forGetter(w -> List.copyOf(w.occupied))
	).apply(i, (id, attackers, defenders, reason, startTick, score, occupied) -> {
		War w = new War(id, reason, startTick);
		w.attackers.addAll(attackers);
		w.defenders.addAll(defenders);
		w.score.putAll(score);
		w.occupied.addAll(occupied);
		return w;
	}));

	private static final Codec<Appointment> APPOINTMENT = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(Appointment::kingdomId),
		StateCodecs.PLAYER.fieldOf("player").forGetter(Appointment::player),
		Limits.oneOf(Role.class).fieldOf("role").forGetter(Appointment::role),
		Codec.INT.optionalFieldOf("army").forGetter(Appointment::armyId)
	).apply(i, Appointment::new));

	private record NumberedResearch(int kingdomId, ResearchState research) {
	}

	private static final Codec<NumberedResearch> RESEARCH = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(NumberedResearch::kingdomId),
		Codec.STRING.listOf().optionalFieldOf("finished", List.of()).forGetter(n -> List.copyOf(n.research.finished)),
		Codec.STRING.optionalFieldOf("active", "").forGetter(n -> n.research.active),
		Codec.LONG.optionalFieldOf("remaining_ticks", 0L).forGetter(n -> n.research.remainingTicks),
		Codec.STRING.listOf().optionalFieldOf("queue", List.of()).forGetter(n -> n.research.queue),
		Codec.INT.listOf().optionalFieldOf("speeded_by", List.of()).forGetter(n -> List.copyOf(n.research.speededBy)),
		Codec.STRING.listOf().optionalFieldOf("half_done", List.of()).forGetter(n -> List.copyOf(n.research.halfDone)),
		Codec.STRING.optionalFieldOf("waiting_for", "").forGetter(n -> n.research.waitingFor)
	).apply(i, (kingdomId, finished, active, remainingTicks, queue, speededBy, halfDone, waitingFor) -> {
		ResearchState r = new ResearchState();
		r.finished.addAll(finished);
		r.active = active;
		r.remainingTicks = remainingTicks;
		r.queue.addAll(queue);
		r.speededBy.addAll(speededBy);
		r.halfDone.addAll(halfDone);
		r.waitingFor = waitingFor;
		return new NumberedResearch(kingdomId, r);
	}));

	private static List<NumberedResearch> numbered(Map<Integer, ResearchState> research) {
		return research.entrySet().stream().map(e -> new NumberedResearch(e.getKey(), e.getValue())).toList();
	}

	static final Codec<MilitaryState> MILITARY = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("last_id", 0).forGetter(m -> m.lastId),
		ARMY.listOf().optionalFieldOf("armies", List.of()).forGetter(m -> m.armies),
		CRAFT.listOf().optionalFieldOf("crafts", List.of()).forGetter(m -> m.crafts),
		BATTLE.listOf().optionalFieldOf("battles", List.of()).forGetter(m -> m.battles),
		WAR.listOf().optionalFieldOf("wars", List.of()).forGetter(m -> m.wars),
		APPOINTMENT.listOf().optionalFieldOf("appointments", List.of()).forGetter(m -> m.appointments),
		Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("switches", Map.of()).forGetter(m -> m.switches),
		RESEARCH.listOf().optionalFieldOf("research", List.of()).forGetter(m -> numbered(m.research)),
		Codec.INT.listOf().optionalFieldOf("captured", List.of()).forGetter(m -> List.copyOf(m.captured)),
		Codec.mapPair(Codec.INT.listOf().optionalFieldOf("alarms", List.of()),
			NewsCodecs.RADAR_TRACK.listOf().optionalFieldOf("radar_tracks", List.of()))
			.forGetter(m -> Pair.of(List.copyOf(m.alarms), m.radarTracks)),
		GunsmithCodecs.WORK.optionalFieldOf("gunsmiths", List.of()).forGetter(m -> List.copyOf(m.gunsmiths.entrySet())),
		ArmyLifeCodecs.CHESTS.optionalFieldOf("chests", Map.of()).forGetter(m -> m.chests),
		ArmyLifeCodecs.TRAINING.listOf().optionalFieldOf("training", List.of()).forGetter(m -> m.training),
		MESSAGE.listOf().optionalFieldOf("messages", List.of()).forGetter(m -> m.messages),
		NewsCodecs.REPORT.listOf().optionalFieldOf("reports", List.of()).forGetter(m -> List.copyOf(m.reports.values())),
		Codec.mapPair(WarCodecs.RECORDS.optionalFieldOf("war_records", new WarRecords()),
			PortalCodecs.SAVED.optionalFieldOf("portals", PortalCodecs.Saved.NONE))
			.forGetter(m -> Pair.of(m.records, PortalCodecs.Saved.of(m)))
	).apply(i, (lastId, armies, crafts, battles, wars, appointments, switches, research, captured, alarms,
			gunsmiths, chests, training, messages, reports, recordsAndPortals) -> {
		MilitaryState m = new MilitaryState();
		m.lastId = lastId;
		m.armies.addAll(armies);
		m.crafts.addAll(crafts);
		m.battles.addAll(battles);
		m.wars.addAll(wars);
		m.appointments.addAll(appointments);
		m.switches.putAll(switches);
		research.forEach(n -> m.research.put(n.kingdomId(), n.research()));
		m.captured.addAll(captured);
		m.alarms.addAll(alarms.getFirst());
		m.radarTracks.addAll(alarms.getSecond());
		gunsmiths.forEach(e -> m.gunsmiths.put(e.getKey(), e.getValue()));
		m.chests.putAll(chests);
		m.training.addAll(training);
		m.messages.addAll(messages);
		reports.forEach(report -> m.reports.put(report.villageId(), report));
		m.records = recordsAndPortals.getFirst().copy();
		recordsAndPortals.getSecond().restore(m);
		return m;
	}));

	private MilitaryCodecs() {
	}
}
