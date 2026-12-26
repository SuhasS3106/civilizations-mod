package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarDifficulty;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Orders;
import io.github.suhass3106.civilizations.sim.military.PlaytestSwitch;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.SquadReport;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.phys.Vec3;

public final class ArmyCommands {
	private static final int MOST_SPAWNED = 480;

	private static final String SKIRMISH = "skirmish";
	private static final double SKIRMISH_DISTANCE = 12;
	private static final String BRAIN = "brain";
	private static final String ENEMY_BRAIN = "enemyBrain";

	private ArmyCommands() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> playtest() {
		LiteralArgumentBuilder<CommandSourceStack> playtest = Commands.literal("playtest");
		for (PlaytestSwitch playtestSwitch : PlaytestSwitch.values()) {
			LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal(playtestSwitch.id())
				.executes(context -> showSwitch(context, playtestSwitch));
			for (String choice : playtestSwitch.choices()) {
				node.then(Commands.literal(choice).executes(context -> setSwitch(context, playtestSwitch, choice)));
			}
			playtest.then(node);
		}
		return playtest;
	}

	public static LiteralArgumentBuilder<CommandSourceStack> army() {
		LiteralArgumentBuilder<CommandSourceStack> army = Commands.literal("army");
		ArmyLifeCommands.addTo(army);
		return army
			.then(Commands.literal("list").executes(ArmyCommands::list))
			.then(Commands.literal("create")
				.then(Commands.argument("name", StringArgumentType.greedyString()).executes(ArmyCommands::create)))
			.then(Commands.literal("disband")
				.then(Commands.argument("army", IntegerArgumentType.integer(1)).executes(ArmyCommands::disband)))
			.then(Commands.literal("battle")
				.then(Commands.argument("army", IntegerArgumentType.integer(1))
					.then(Commands.argument("enemy", IntegerArgumentType.integer(1)).executes(ArmyCommands::battle))))
			.then(Commands.literal("spawn")
				.then(Commands.argument("unit", IdentifierArgument.id())
					.then(Commands.argument("count", IntegerArgumentType.integer(1, MOST_SPAWNED))
						.executes(ArmyCommands::spawn))))
			.then(Commands.literal("skirmish")
				.then(Commands.argument("unit", IdentifierArgument.id())
					.then(Commands.argument("enemyUnit", IdentifierArgument.id())
						.then(Commands.argument("count", IntegerArgumentType.integer(1, MOST_SPAWNED))
							.executes(ArmyCommands::skirmish)
							.then(Commands.literal("brains")
								.then(Commands.argument(BRAIN, IntegerArgumentType.integer(0, BrainLevel.values().length))
									.then(Commands.argument(ENEMY_BRAIN,
											IntegerArgumentType.integer(0, BrainLevel.values().length))
										.executes(ArmyCommands::skirmishOfBrains))))))))
			.then(RoleCommands.role())
			.then(ReserveCommands.reserve())
			.then(ReserveCommands.wake())
			.then(FlightCommands.fly())
			.then(MineCommands.mine())
			.then(order());
	}

	private static LiteralArgumentBuilder<CommandSourceStack> order() {
		return Commands.literal("order")
			.then(Commands.argument("squad", IntegerArgumentType.integer(1))
				.then(Commands.argument("order", StringArgumentType.word())
					.executes(context -> order(context, here(context.getSource())))
					.then(target("area", "radius", (place, radius) -> new OrderTarget.Area(place, radius)))
					.then(target("squad", "id", (place, id) -> new OrderTarget.SquadTarget(id)))
					.then(target("craft", "id", (place, id) -> new OrderTarget.CraftTarget(id)))
					.then(target("settlement", "id", (place, id) -> new OrderTarget.Settlement(id)))));
	}

	private interface TargetMaker {
		OrderTarget make(Vec3d place, int number);
	}

	private static LiteralArgumentBuilder<CommandSourceStack> target(String kind, String number, TargetMaker maker) {
		return Commands.literal(kind).then(Commands.argument(number, IntegerArgumentType.integer(1))
			.executes(context -> order(context,
				maker.make(position(context.getSource()), IntegerArgumentType.getInteger(context, number)))));
	}

	public static LiteralArgumentBuilder<CommandSourceStack> war() {
		return Commands.literal("war")
			.then(betweenKingdoms("declare", ArmyCommands::declare))
			.then(betweenKingdoms("end", ArmyCommands::end))
			.then(difficulty())
			.then(PlanCommands.plans())
			.then(WeaponCommands.weapon());
	}

	private static LiteralArgumentBuilder<CommandSourceStack> difficulty() {
		LiteralArgumentBuilder<CommandSourceStack> node = Commands.literal("difficulty")
			.executes(ArmyCommands::showDifficulty);
		for (WarDifficulty value : WarDifficulty.values()) {
			node.then(Commands.literal(value.id()).executes(context -> setDifficulty(context, value)));
		}
		return node;
	}

	private static int showDifficulty(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		return succeed(context, Component.translatable("civilizations.command.war_difficulty",
			WarDifficulty.of(civ.state()).id()));
	}

	private static int setDifficulty(CommandContext<CommandSourceStack> context, WarDifficulty difficulty) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		difficulty.set(civ.state());
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.command.war_difficulty", difficulty.id()));
	}

	private interface PairAction {
		int run(CommandSourceStack source, CivWorldState state, Kingdom from, Kingdom to);
	}

	private static LiteralArgumentBuilder<CommandSourceStack> betweenKingdoms(String name, PairAction action) {
		return Commands.literal(name)
			.then(Commands.argument("from", IntegerArgumentType.integer(1))
				.then(Commands.argument("to", IntegerArgumentType.integer(1))
					.executes(context -> onPair(context, action))));
	}

	private static int onPair(CommandContext<CommandSourceStack> context, PairAction action) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		Optional<Kingdom> from = Kingdoms.byId(civ.state(), IntegerArgumentType.getInteger(context, "from"));
		Optional<Kingdom> to = Kingdoms.byId(civ.state(), IntegerArgumentType.getInteger(context, "to"));
		if (from.isEmpty() || to.isEmpty() || from.get().id == to.get().id) {
			return fail(context, "civilizations.message.no_such_kingdom");
		}
		int result = action.run(context.getSource(), civ.state(), from.get(), to.get());
		civ.markDirty();
		return result;
	}

	private static int declare(CommandSourceStack source, CivWorldState state, Kingdom from, Kingdom to) {
		if (!hasRight(source, state, from.id, Right.DIPLOMACY)) {
			source.sendFailure(Component.translatable("civilizations.message.no_right",
				Right.DIPLOMACY.name().toLowerCase(Locale.ROOT)));
			return 0;
		}
		if (source.getPlayer() != null && Members.of(state, from.id).size() >= 2 && !from.rulerDecidesAlone) {
			PlayerRef ref = new PlayerRef(source.getPlayer().getUUID());
			Votes.OpenResult result = Votes.open(state, from.id, ref, Vote.Subject.WAR, to.id,
				Optional.empty(), List.of(), state.lastTick, System.currentTimeMillis());
			if (result instanceof Votes.Opened opened) {
				source.sendSuccess(() -> Component.translatable("civilizations.command.vote.opened",
					opened.vote().id()), false);
				return 1;
			}
			if (result instanceof Votes.Refused) {
				source.sendFailure(Component.translatable("civilizations.command.vote.refused"));
				return 0;
			}
			Optional<War> started = Wars.between(state, from.id, to.id);
			if (started.isPresent()) {
				War war = started.get();
				source.sendSuccess(() -> Component.translatable("civilizations.command.war_started", war.id,
					names(state, war.attackers), names(state, war.defenders)), false);
			}
			return 1;
		}
		War war = Wars.declare(state, from, to, "command", state.lastTick);
		source.sendSuccess(() -> Component.translatable("civilizations.command.war_started", war.id,
			names(state, war.attackers), names(state, war.defenders)), false);
		return 1;
	}

	private static String names(CivWorldState state, Set<Integer> kingdoms) {
		return kingdoms.stream()
			.flatMap(id -> Kingdoms.byId(state, id).stream())
			.map(k -> k.name)
			.collect(Collectors.joining(", "));
	}

	private static int end(CommandSourceStack source, CivWorldState state, Kingdom from, Kingdom to) {
		if (!hasRight(source, state, from.id, Right.DIPLOMACY)) {
			source.sendFailure(Component.translatable("civilizations.message.no_right",
				Right.DIPLOMACY.name().toLowerCase(Locale.ROOT)));
			return 0;
		}
		Optional<War> war = Wars.between(state, from.id, to.id);
		if (war.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.command.no_war"));
			return 0;
		}
		Wars.end(state, war.get().id);
		source.sendSuccess(() -> Component.translatable("civilizations.command.war_ended"), false);
		return 1;
	}

	private static int showSwitch(CommandContext<CommandSourceStack> context, PlaytestSwitch playtestSwitch) {
		String value = playtestSwitch.value(CivServer.get(context.getSource().getServer()).state());
		return succeed(context, Component.translatable("civilizations.command.playtest", playtestSwitch.id(), value));
	}

	private static int setSwitch(CommandContext<CommandSourceStack> context, PlaytestSwitch playtestSwitch, String choice) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		playtestSwitch.set(civ.state(), choice);
		civ.markDirty();
		return showSwitch(context, playtestSwitch);
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		CivWorldState state = CivServer.get(context.getSource().getServer()).state();
		return onKingdom(context, kingdom -> {
			List<Army> armies = state.military.armies.stream().filter(a -> a.kingdomId == kingdom.id && !a.garrison)
				.toList();
			return succeed(context, armies.isEmpty()
				? Component.translatable("civilizations.command.no_armies")
				: ComponentUtils.formatList(armies, Component.literal("\n"), ArmyCommands::describe));
		});
	}

	private static Component describe(Army army) {
		MutableComponent text = Component.literal("#" + army.id + " " + army.name);
		army.squads.forEach(squad -> text
			.append("\n  squad " + squad.id + " " + squad.unitId + " x" + squad.members.size() + " " + squad.order.type() + ": ")
			.append(describe(squad.report)));
		return text;
	}

	static Component describe(SquadReport report) {
		return report.state() == SquadReport.State.CANNOT
			? Component.translatable("civilizations.report.cannot." + report.reason())
			: Component.translatable("civilizations.report." + report.state().name().toLowerCase(Locale.ROOT));
	}

	private static int create(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		return onKingdom(context, kingdom -> {
			if (!hasRight(context.getSource(), civ.state(), kingdom.id, Right.RECRUIT)) {
				return noRight(context, Right.RECRUIT);
			}
			Army army = Armies.create(civ.state(), kingdom.id, StringArgumentType.getString(context, "name"));
			civ.markDirty();
			return succeed(context, Component.translatable("civilizations.command.army_created", army.name, army.id));
		});
	}

	private static int disband(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		int id = IntegerArgumentType.getInteger(context, "army");
		Optional<Army> army = Armies.byId(civ.state(), id);
		if (army.isEmpty()) {
			return fail(context, "civilizations.command.no_army", id);
		}
		if (!hasRight(context.getSource(), civ.state(), army.get().kingdomId, Right.RECRUIT)) {
			return noRight(context, Right.RECRUIT);
		}
		Armies.disband(civ.state(), id);
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.command.army_disbanded", army.get().name));
	}

	private static int spawn(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		String unitId = IdentifierArgument.getId(context, "unit").toString();
		Optional<UnitType> unit = CivilizationsMod.MILITARY.catalog().unit(unitId).filter(u -> !u.isCraft());
		if (unit.isEmpty()) {
			return fail(context, "civilizations.command.unknown_unit", unitId);
		}
		return onKingdom(context, kingdom -> {
			int count = IntegerArgumentType.getInteger(context, "count");
			Army army = spawn(civ.state(), kingdom, unit.get(), count, position(context.getSource()));
			civ.markDirty();
			return succeed(context, Component.translatable("civilizations.command.army_spawned", count, army.id));
		});
	}

	public static Army spawn(CivWorldState state, Kingdom kingdom, UnitType unit, int count, Vec3d place) {
		Village home = Villages.byId(state, kingdom.capitalId).orElseThrow();
		Army army = Armies.create(state, kingdom.id, kingdom.name);
		army.homeVillageId = home.id;
		addSoldiers(state, army, home, unit, count, place);
		return army;
	}

	private static Optional<UnitType> soldierUnit(CommandContext<CommandSourceStack> context, String argument) {
		return CivilizationsMod.MILITARY.catalog().unit(IdentifierArgument.getId(context, argument).toString())
			.filter(unit -> !unit.isCraft());
	}

	private static int skirmish(CommandContext<CommandSourceStack> context) {
		return skirmish(context, (own, enemy) -> {
			CivWorldState state = CivServer.get(context.getSource().getServer()).state();
			state.military.brainsForTests.remove(own.kingdomId);
			state.military.brainsForTests.remove(enemy.kingdomId);
			return Component.translatable("civilizations.command.battle_started", own.id, enemy.id);
		});
	}

	private static int skirmishOfBrains(CommandContext<CommandSourceStack> context) {
		return skirmish(context, (own, enemy) -> {
			CivWorldState state = CivServer.get(context.getSource().getServer()).state();
			removeTheLastTest(state);
			state.military.armiesOfTheLastTest.addAll(List.of(own.id, enemy.id));
			state.military.brainsForTests.put(own.kingdomId, brain(context, BRAIN));
			state.military.brainsForTests.put(enemy.kingdomId, brain(context, ENEMY_BRAIN));
			return Component.translatable("civilizations.command.battle_of_brains",
				own.id, brainName(brain(context, BRAIN)), enemy.id, brainName(brain(context, ENEMY_BRAIN)));
		});
	}

	private static void removeTheLastTest(CivWorldState state) {
		List<Integer> armies = List.copyOf(state.military.armiesOfTheLastTest);
		state.military.battles.removeIf(battle -> battle.sides.stream()
			.anyMatch(side -> side.armyIds().stream().anyMatch(armies::contains)));
		armies.forEach(id -> Armies.disband(state, id));
		state.military.armiesOfTheLastTest.clear();
	}

	private static Optional<BrainLevel> brain(CommandContext<CommandSourceStack> context, String argument) {
		int number = IntegerArgumentType.getInteger(context, argument);
		return number == 0 ? Optional.empty() : Optional.of(BrainLevel.values()[number - 1]);
	}

	private static Component brainName(Optional<BrainLevel> level) {
		return level.map(known -> Component.translatable("civilizations.command.brain_level", known.ordinal() + 1))
			.orElseGet(() -> Component.translatable("civilizations.command.brain_rules"));
	}

	private static int skirmish(CommandContext<CommandSourceStack> context, BiFunction<Army, Army, Component> prepare) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		CivWorldState state = civ.state();
		for (String argument : List.of("unit", "enemyUnit")) {
			if (soldierUnit(context, argument).isEmpty()) {
				return fail(context, "civilizations.command.unknown_unit", IdentifierArgument.getId(context, argument));
			}
		}
		return onKingdom(context, kingdom -> {
			Optional<Kingdom> enemy = state.kingdoms.stream()
				.filter(other -> other.id != kingdom.id && Villages.byId(state, other.capitalId).isPresent())
				.min(Comparator.comparing(other -> !Wars.atWar(state, kingdom.id, other.id)));
			if (enemy.isEmpty()) {
				return fail(context, "civilizations.message.no_such_kingdom");
			}
			if (!Wars.atWar(state, kingdom.id, enemy.get().id)) {
				Wars.declare(state, kingdom, enemy.get(), SKIRMISH, state.lastTick);
			}
			int count = IntegerArgumentType.getInteger(context, "count");
			LevelGround ground = new LevelGround(context.getSource().getLevel());
			Vec3d place = ground.onTheGround(position(context.getSource()));
			Vec3d apart = new Vec3d(0, 0, SKIRMISH_DISTANCE);
			Army own = spawn(state, kingdom, soldierUnit(context, "unit").orElseThrow(), count,
				ground.onTheGround(place.subtract(apart)));
			Army other = spawn(state, enemy.get(), soldierUnit(context, "enemyUnit").orElseThrow(), count,
				ground.onTheGround(place.add(apart)));
			Component message = prepare.apply(own, other);
			startBattle(state, own, other, place);
			civ.markDirty();
			return succeed(context, message);
		});
	}

	private static int battle(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		CivWorldState state = civ.state();
		int first = IntegerArgumentType.getInteger(context, "army");
		int second = IntegerArgumentType.getInteger(context, "enemy");
		for (int id : List.of(first, second)) {
			if (Armies.byId(state, id).isEmpty()) {
				return fail(context, "civilizations.command.no_army", id);
			}
			if (Battles.battleOf(state, id).isPresent()) {
				return fail(context, "civilizations.command.army_in_battle", id);
			}
		}
		if (first == second) {
			return fail(context, "civilizations.command.army_in_battle", first);
		}
		startBattle(state, Armies.byId(state, first).orElseThrow(), Armies.byId(state, second).orElseThrow(),
			position(context.getSource()));
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.command.battle_started", first, second));
	}

	public static Battle startBattle(CivWorldState state, Army first, Army second, Vec3d place) {
		first.squads.forEach(squad -> squad.order =
			Order.of(Order.ATTACK, new OrderTarget.Place(place), squad.order.giver(), state.lastTick));
		second.squads.forEach(squad -> squad.order =
			Order.of(Order.ATTACK, new OrderTarget.Place(place), squad.order.giver(), state.lastTick));
		return Battles.start(state, CivServer.battleRules(), first, second, place, state.lastTick / Simulation.STEP_TICKS);
	}

	private static void addSoldiers(CivWorldState state, Army army, Village home, UnitType unit, int count, Vec3d place) {
		int squads = Math.ceilDiv(count, unit.squad().maximum());
		NameGenerator names = new NameGenerator(home.seed);
		for (int i = 0; i < squads; i++) {
			Squad squad = Armies.addSquad(state, army, unit.id(), place);
			int members = count / squads + (i < count % squads ? 1 : 0);
			for (int m = 0; m < members; m++) {
				Citizen citizen = DebugActions.spawnCitizen(home, null, names);
				Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), unit.id())
					.ifPresent(soldier -> {
						soldier.position = place;
						soldier.ammunition = (int) unit.supply().ammunitionPerDay();
					});
			}
		}
	}

	private static int order(CommandContext<CommandSourceStack> context, OrderTarget target) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		int squadId = IntegerArgumentType.getInteger(context, "squad");
		Order.Giver giver = giver(source, civ.state(), squadId);
		Order order = Order.of(StringArgumentType.getString(context, "order"), target, giver, civ.state().lastTick);
		return switch (Orders.give(civ.state(), CivilizationsMod.MILITARY.catalog(), giver, squadId, order)) {
			case Orders.Refused refused -> fail(context, "civilizations.order.refused." + refused.reasonKey());
			case Orders.Accepted accepted -> {
				civ.markDirty();
				yield succeed(context, Component.translatable("civilizations.order.accepted", squadId, order.type()));
			}
		};
	}

	private static Order.Giver giver(CommandSourceStack source, CivWorldState state, int squadId) {
		Optional<PlayerRef> player = player(source);
		Optional<Kingdom> own = player.flatMap(p -> Roles.kingdomOf(state, p));
		return own.map(kingdom -> Orders.giver(state, kingdom.id, player.get()))
			.orElseGet(() -> Order.Giver.king(Armies.ofSquad(state, squadId).map(a -> a.kingdomId).orElse(0)));
	}

	static int onKingdom(CommandContext<CommandSourceStack> context, Function<Kingdom, Integer> action) {
		CommandSourceStack source = context.getSource();
		CivWorldState state = CivServer.get(source.getServer()).state();
		return player(source).flatMap(p -> Roles.kingdomOf(state, p))
			.or(() -> Villages.nearest(state, Positions.toPos(BlockPos.containing(source.getPosition())))
				.flatMap(v -> Kingdoms.of(state, v.id)))
			.map(action)
			.orElseGet(() -> fail(context, "civilizations.command.no_kingdom_here"));
	}

	private static Optional<PlayerRef> player(CommandSourceStack source) {
		return Optional.ofNullable(source.getPlayer()).map(p -> new PlayerRef(p.getUUID()));
	}

	private static OrderTarget here(CommandSourceStack source) {
		return new OrderTarget.Place(position(source));
	}

	static Vec3d position(CommandSourceStack source) {
		Vec3 position = source.getPosition();
		return new Vec3d(position.x, position.y, position.z);
	}

	static int succeed(CommandContext<CommandSourceStack> context, Component message) {
		context.getSource().sendSuccess(() -> message, false);
		return 1;
	}

	static boolean hasRight(CommandSourceStack source, CivWorldState state, int kingdomId, Right right) {
		if (source.getPlayer() == null) {
			return true;
		}
		return Rights.has(state, kingdomId, new PlayerRef(source.getPlayer().getUUID()), right);
	}

	static int noRight(CommandContext<CommandSourceStack> context, Right right) {
		return fail(context, "civilizations.message.no_right", right.name().toLowerCase(Locale.ROOT));
	}

	static int fail(CommandContext<CommandSourceStack> context, String key, Object... arguments) {
		context.getSource().sendFailure(Component.translatable(key, arguments));
		return 0;
	}
}
