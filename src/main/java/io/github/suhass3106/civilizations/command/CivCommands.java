package io.github.suhass3106.civilizations.command;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.RemoteView;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.military.LevelGround;
import io.github.suhass3106.civilizations.rail.RailRoutePlanner;
import io.github.suhass3106.civilizations.realm.BuildActions;
import io.github.suhass3106.civilizations.sim.military.news.KnownVillages;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.network.CivPayloads;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.network.RealmPayloads;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.IdentifierArgument;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.village.CrowningFlow;
import net.minecraft.core.BlockPos;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TimeDriver;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ArmorStand;

public final class CivCommands {
	private static final long MAX_ADVANCE_DAYS = 365;
	private static final long MAX_ADVANCE_TICKS = MAX_ADVANCE_DAYS * Simulation.DAY_TICKS;
	private static final double MAX_LABOUR_MULTIPLIER = 100;
	private static final long TICKS_IN_A_MINUTE = 1200;

	@FunctionalInterface
	private interface VillageAction {
		Component apply(CommandContext<CommandSourceStack> context, CivServer civ, Village village)
			throws CommandSyntaxException;
	}

	private static final class Refusal extends RuntimeException {
		private final transient Component reason;

		Refusal(Component reason) {
			super(null, null, false, false);
			this.reason = reason;
		}
	}

	private CivCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> add(dispatcher));
	}

	public static void add(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("civ")
			.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
			.then(reputation())
			.then(crown())
			.then(treasury())
			.then(stockpile())
			.then(sim())
			.then(build())
			.then(citizen())
			.then(approval())
			.then(growth())
			.then(villageInfo())
			.then(rail())
			.then(WorldPlanCommands.world())
			.then(KingdomCommands.kingdom())
			.then(KingdomCommands.district())
			.then(KingdomCommands.reputation())
			.then(KingdomCommands.relation())
			.then(KingdomCommands.flag())
			.then(ArmyCommands.playtest())
			.then(ArmyCommands.army())
			.then(ArmyCommands.war())
			.then(PeaceCommands.peace())
			.then(VoteCommands.vote())
			.then(StructureExport.structure())
			.then(debug()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> rail() {
		return Commands.literal("rail")
			.then(Commands.literal("nodes").executes(context -> reply(context.getSource(),
				railNodes(CivServer.get(context.getSource().getServer())))))
			.then(Commands.literal("edges").executes(context -> reply(context.getSource(),
				railEdges(CivServer.get(context.getSource().getServer())))))
			.then(Commands.literal("order")
				.then(Commands.argument("fromNode", IntegerArgumentType.integer(1))
					.then(Commands.argument("toNode", IntegerArgumentType.integer(1))
						.executes(context -> onVillage(context, false, CivCommands::orderLine)))))
			.then(Commands.literal("cancel").then(Commands.argument("edge", IntegerArgumentType.integer(1))
				.executes(CivCommands::cancelLine)))
			.then(Commands.literal("resume").then(Commands.argument("edge", IntegerArgumentType.integer(1))
				.executes(CivCommands::resumeLine)))
			.then(Commands.literal("train")
				.then(Commands.literal("list").executes(context -> reply(context.getSource(),
					trainList(CivServer.get(context.getSource().getServer())))))
				.then(Commands.literal("buy").then(Commands.argument("edge", IntegerArgumentType.integer(1))
					.then(Commands.argument("cars", StringArgumentType.greedyString())
						.executes(context -> onVillage(context, false, CivCommands::buyTrain)))))
				.then(Commands.literal("order").then(Commands.argument("train", IntegerArgumentType.integer(1))
					.then(Commands.argument("item", IdentifierArgument.id())
						.then(Commands.argument("count", LongArgumentType.longArg(0))
							.executes(CivCommands::orderGoods))))));
	}

	private static Component trainList(CivServer civ) {
		List<String> lines = new ArrayList<>();
		for (TrainState train : civ.state().rail.trains) {
			lines.add("#" + train.id + " line " + train.mainEdgeId + " " + train.phase + " at node " + train.atNode
				+ " food " + train.food + " cargo " + train.cargo + " passengers " + train.passengers.size()
				+ " orders " + train.orders);
		}
		return lines.isEmpty() ? Component.translatable("civilizations.command.no_trains")
			: Component.literal(String.join("\n", lines));
	}

	private static void requireRight(CommandContext<CommandSourceStack> context, CivServer civ, Village village, Right right) {
		Kingdoms.of(civ.state(), village.id).ifPresent(kingdom -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), kingdom.id, right)) {
				throw new Refusal(Component.translatable("civilizations.message.no_right",
					right.name().toLowerCase(Locale.ROOT)));
			}
		});
	}

	private static Component buyTrain(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRuled(civ, village);
		requireRight(context, civ, village, Right.TRAINS);
		List<CarKind> cars;
		try {
			cars = TrainDispatch.parseCars(StringArgumentType.getString(context, "cars"));
		} catch (IllegalArgumentException e) {
			throw new Refusal(Component.literal(e.getMessage()));
		}
		return switch (TrainDispatch.buy(civ.state(), village.id, IntegerArgumentType.getInteger(context, "edge"), cars, CivilizationsMod.CONFIG.trainLocomotivePrice(), CivilizationsMod.CONFIG.trainCarPrice())) {
			case TrainDispatch.Refused refused -> throw new Refusal(Component.literal(refused.reason()));
			case TrainDispatch.Bought bought -> Component.translatable("civilizations.command.train_bought", bought.trainId());
		};
	}

	private static int orderGoods(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		Optional<TrainState> train = civ.state().rail.train(IntegerArgumentType.getInteger(context, "train"));
		if (train.isEmpty()) {
			context.getSource().sendFailure(Component.translatable("civilizations.command.no_such_train"));
			return 0;
		}
		Optional<Kingdom> owner = Kingdoms.of(civ.state(), train.get().villageId);
		if (owner.isPresent() && !ArmyCommands.hasRight(context.getSource(), civ.state(), owner.get().id, Right.TRAINS)) {
			return ArmyCommands.noRight(context, Right.TRAINS);
		}
		String item = IdentifierArgument.getId(context, "item").toString();
		long count = LongArgumentType.getLong(context, "count");
		if (count == 0) {
			train.get().orders.remove(item);
		} else {
			train.get().orders.put(item, count);
		}
		civ.markDirty();
		return reply(context.getSource(),
			Component.translatable("civilizations.command.train_carries", train.get().id, count, item));
	}

	private static int resumeLine(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		int edgeId = IntegerArgumentType.getInteger(context, "edge");
		Optional<Kingdom> owner = civ.state().rail.edge(edgeId).flatMap(e -> Kingdoms.of(civ.state(), e.ownerVillageId));
		if (owner.isPresent() && !ArmyCommands.hasRight(context.getSource(), civ.state(), owner.get().id, Right.TRAINS)) {
			return ArmyCommands.noRight(context, Right.TRAINS);
		}
		civ.railResumes().add(edgeId);
		return reply(context.getSource(), Component.translatable("civilizations.command.rail_resume"));
	}

	private static Component railNodes(CivServer civ) {
		List<String> lines = new ArrayList<>();
		for (RailNode node : civ.state().rail.nodes) {
			lines.add("#" + node.id() + " village " + node.villageId() + " " + node.outward().name().toLowerCase(Locale.ROOT)
				+ " at " + (int) node.position().x() + " " + (int) node.position().y() + " " + (int) node.position().z()
				+ (node.stationBuildingId() == RailNode.NO_STATION ? " no station" : ""));
		}
		return lines.isEmpty() ? Component.translatable("civilizations.command.no_rail_nodes")
			: Component.literal(String.join("\n", lines));
	}

	private static Component railEdges(CivServer civ) {
		List<String> lines = new ArrayList<>();
		for (RailEdge edge : civ.state().rail.edges) {
			if (edge.kind == EdgeKind.MAIN) {
				lines.add("#" + edge.id + " " + edge.fromNode + " to " + edge.toNode + " " + edge.status
					+ " owner " + edge.ownerVillageId
					+ (edge.segments.isEmpty() ? "" : " length " + Math.round(edge.length())
					+ " built " + Math.round(edge.builtDistance))
					+ (edge.blockedAt == null ? "" : " blocked at " + edge.blockedAt.x() + " " + edge.blockedAt.y()
					+ " " + edge.blockedAt.z()));
			}
		}
		return lines.isEmpty() ? Component.translatable("civilizations.command.no_rail_lines")
			: Component.literal(String.join("\n", lines));
	}

	private static Component orderLine(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRuled(civ, village);
		requireRight(context, civ, village, Right.TRAINS);
		int from = IntegerArgumentType.getInteger(context, "fromNode");
		int to = IntegerArgumentType.getInteger(context, "toNode");
		return switch (RailOrders.order(civ.state(), village.id, from, to)) {
			case RailOrders.Refused refused -> throw new Refusal(Component.literal(refused.reason()));
			case RailOrders.Ordered ordered -> {
				RailRoutePlanner.submit(context.getSource().getServer(), civ, ordered.edgeId());
				yield Component.translatable("civilizations.command.line_ordered", ordered.edgeId());
			}
		};
	}

	private static int cancelLine(CommandContext<CommandSourceStack> context) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		int edgeId = IntegerArgumentType.getInteger(context, "edge");
		Optional<Kingdom> owner = civ.state().rail.edge(edgeId).flatMap(e -> Kingdoms.of(civ.state(), e.ownerVillageId));
		if (owner.isPresent() && !ArmyCommands.hasRight(context.getSource(), civ.state(), owner.get().id, Right.TRAINS)) {
			return ArmyCommands.noRight(context, Right.TRAINS);
		}
		long refund = RailOrders.cancel(civ.state(), edgeId);
		civ.markDirty();
		return reply(context.getSource(), refund > 0
			? Component.translatable("civilizations.message.line_cancelled_refund", refund)
			: Component.translatable("civilizations.command.line_cancelled"));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> growth() {
		return Commands.literal("growth")
			.then(villageLiteral("on", (context, civ, village) -> setGrowth(civ, village, true)))
			.then(villageLiteral("off", (context, civ, village) -> setGrowth(civ, village, false)))
			.then(villageLiteral("status", CivCommands::growthStatus))
			.then(villageLiteral("now", CivCommands::growNow));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> villageLiteral(String name, VillageAction action) {
		return Commands.literal(name)
			.executes(context -> onVillage(context, false, action))
			.then(villageArgument().executes(context -> onVillage(context, true, action)));
	}

	private static void requireRuled(CivServer civ, Village village) {
		if (!Kingdoms.playerRules(civ.state(), village)) {
			throw new Refusal(Component.translatable("civilizations.command.growth_unclaimed", village.name));
		}
	}

	private static Component setGrowth(CivServer civ, Village village, boolean on) {
		requireRuled(civ, village);
		village.autoGrowth = on;
		return Component.translatable(on ? "civilizations.command.growth_on" : "civilizations.command.growth_off");
	}

	private static LiteralArgumentBuilder<CommandSourceStack> villageInfo() {
		return Commands.literal("village")
			.executes(context -> onVillage(context, false, CivCommands::villageStatus))
			.then(villageArgument().executes(context -> onVillage(context, true, CivCommands::villageStatus)));
	}

	private static Component villageStatus(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		KnownVillages.TownReport view = knownView(context, civ, village);
		long goods = view.report().goods().values().stream().mapToLong(Long::longValue).sum();
		if (view.ageTicks().isPresent()) {
			long minutes = view.ageTicks().getAsLong() / TICKS_IN_A_MINUTE;
			return Component.translatable("civilizations.command.village_report", view.village().name,
				minutes, view.report().food(), view.report().citizens(), view.report().soldiers(), goods);
		}
		return Component.translatable("civilizations.command.village_info", view.village().name,
			view.report().food(), view.report().citizens(), view.report().soldiers(), goods,
			view.village().buildings.size());
	}

	private static KnownVillages.TownReport knownView(CommandContext<CommandSourceStack> context, CivServer civ,
			Village village) {
		Optional<Vec3d> playerPlace = context.getSource().getLevel() == context.getSource().getServer().overworld()
			? Optional.of(LevelGround.vector(context.getSource().getPosition())) : Optional.empty();
		KnownVillages.TownReport view = civ.knownVillages().inspect(civ.state(), village, playerPlace);
		view.ageTicks().ifPresent(ticks -> context.getSource().sendSuccess(
			() -> Component.translatable("civilizations.message.no_news_from", view.village().name,
				ticks / TICKS_IN_A_MINUTE),
			false));
		return view;
	}

	private static Component growthStatus(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRuled(civ, village);
		Village shown = knownView(context, civ, village).village();
		return Component.translatable("civilizations.command.growth_status",
			shown.autoGrowth ? "on" : "off",
			shown.need == null ? "none" : shown.need.name().toLowerCase(Locale.ROOT),
			shown.growthJobId == null ? "none" : "#" + shown.growthJobId,
			civ.config().growthReserve());
	}

	private static Component growNow(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRuled(civ, village);
		village.need = GrowthNeeds.need(village, civ.config()).orElse(null);
		if (village.need == null) {
			return Component.translatable("civilizations.command.growth_nothing");
		}
		return Component.literal(GrowthService.runNow(context.getSource().getServer().overworld(), village));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> reputation() {
		return Commands.literal("rep")
			.then(Commands.literal("set").then(villageArgument().then(valueArgument(
				(context, civ, village) -> setReputation(context, civ, village, true)))))
			.then(Commands.literal("add").then(villageArgument().then(valueArgument(
				(context, civ, village) -> setReputation(context, civ, village, false)))));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, Integer> valueArgument(VillageAction action) {
		return Commands.argument("value", IntegerArgumentType.integer())
			.executes(context -> onVillage(context, true, action));
	}

	private static Component setReputation(CommandContext<CommandSourceStack> context, CivServer civ, Village village,
			boolean replace) throws CommandSyntaxException {
		Kingdom kingdom = Kingdoms.of(civ.state(), village.id)
			.orElseThrow(() -> new Refusal(
				Component.translatable("civilizations.command.settlement_no_kingdom", village.name)));
		PlayerRef player = new PlayerRef(context.getSource().getPlayerOrException().getUUID());
		int value = IntegerArgumentType.getInteger(context, "value");
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		if (replace) {
			DebugActions.setReputation(kingdom, player, value, day);
		} else {
			DebugActions.addReputation(kingdom, player, value, day);
		}
		return Component.translatable("civilizations.command.reputation", kingdom.name,
			kingdom.reputation.getOrDefault(player, 0));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> crown() {
		return Commands.literal("crown")
			.executes(context -> onVillage(context, false, false, CivCommands::crownVillage))
			.then(villageArgument().executes(context -> onVillage(context, true, CivCommands::crownVillage)));
	}

	private static Component crownVillage(CommandContext<CommandSourceStack> context, CivServer civ, Village village)
			throws CommandSyntaxException {
		return CrowningFlow.crown(context.getSource().getPlayerOrException(), village, true).map(
			message -> {
				throw new Refusal(Component.literal(message));
			},
			text -> Component.translatable("civilizations.command.crowned", village.name, village.citizens.size(),
				village.buildings.size()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> treasury() {
		return Commands.literal("treasury").then(Commands.literal("add").then(
			Commands.argument("amount", LongArgumentType.longArg(1))
				.executes(context -> onVillage(context, false, CivCommands::addTreasury))
				.then(villageArgument().executes(context -> onVillage(context, true, CivCommands::addTreasury)))));
	}

	private static Component addTreasury(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		long amount = LongArgumentType.getLong(context, "amount");
		if (!village.treasury.canDeposit(amount)) {
			throw new Refusal(Component.translatable("civilizations.command.treasury_overflow", village.name));
		}
		DebugActions.addTreasury(village, amount);
		return Component.translatable("civilizations.command.treasury", village.treasury.balance());
	}

	private static LiteralArgumentBuilder<CommandSourceStack> stockpile() {
		return Commands.literal("stockpile").then(Commands.literal("add").then(Commands.literal("wood").then(
			Commands.argument("amount", LongArgumentType.longArg(1))
				.executes(context -> onVillage(context, false, CivCommands::addWood))
				.then(villageArgument().executes(context -> onVillage(context, true, CivCommands::addWood))))));
	}

	private static Component addWood(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		long stored = DebugActions.addWood(village, LongArgumentType.getLong(context, "amount"));
		if (stored == 0) {
			throw new Refusal(Component.translatable("civilizations.command.stockpile_full", village.name));
		}
		return Component.translatable("civilizations.command.stockpile_wood", stored,
			village.stockpile.count(Goods.WOOD));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> sim() {
		return Commands.literal("sim")
			.then(Commands.literal("advance").then(Commands.argument("amount", IntegerArgumentType.integer(1))
				.then(Commands.literal("days").executes(context -> advance(context, Simulation.DAY_TICKS)))
				.then(Commands.literal("ticks").executes(context -> advance(context, 1)))))
			.then(Commands.literal("pause").executes(context -> pause(context, true)))
			.then(Commands.literal("resume").executes(context -> pause(context, false)));
	}

	private static int advance(CommandContext<CommandSourceStack> context, long ticksPerUnit) {
		CommandSourceStack source = context.getSource();
		long ticks = IntegerArgumentType.getInteger(context, "amount") * ticksPerUnit;
		if (ticks > MAX_ADVANCE_TICKS) {
			return fail(source, Component.translatable("civilizations.command.advance_too_long", MAX_ADVANCE_DAYS));
		}
		CivServer civ = CivServer.get(source.getServer());
		civ.clock().advance(ticks);
		long target = civ.clock().simTime(civ.worldTime(source.getServer()));
		long previous;
		do {
			previous = civ.state().lastTick;
			TimeDriver.tick(source.getServer());
		} while (civ.state().lastTick < target && civ.state().lastTick != previous);
		civ.markDirty();
		return reply(source, Component.translatable("civilizations.command.sim_time", civ.state().lastTick));
	}

	private static int pause(CommandContext<CommandSourceStack> context, boolean paused) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		if (paused) {
			civ.clock().pause();
		} else {
			civ.clock().resume();
		}
		civ.markDirty();
		return reply(source, Component.translatable(paused
			? "civilizations.command.sim_paused"
			: "civilizations.command.sim_resumed"));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build() {
		return Commands.literal("build")
			.then(Commands.literal("finish")
				.executes(context -> onVillage(context, false, CivCommands::finishFirstJob))
				.then(Commands.argument("job", IntegerArgumentType.integer())
					.executes(context -> onVillage(context, false, CivCommands::finishNamedJob))))
			.then(Commands.literal("speed").then(Commands.argument("multiplier",
					DoubleArgumentType.doubleArg(Double.MIN_NORMAL, MAX_LABOUR_MULTIPLIER))
				.executes(CivCommands::setLabourSpeed)))
			.then(Commands.literal("place").then(Commands.argument("building", IdentifierArgument.id())
				.suggests(CivCommands::suggestBuildings)
				.executes(context -> place(context, 1))
				.then(Commands.argument("level", IntegerArgumentType.integer(1))
					.executes(context -> place(context, IntegerArgumentType.getInteger(context, "level"))))))
			.then(Commands.literal("upgrade").then(Commands.argument("id", IntegerArgumentType.integer(1))
				.executes(context -> onVillage(context, false, CivCommands::upgradeBuilding))))
			.then(Commands.literal("demolish").then(Commands.argument("id", IntegerArgumentType.integer(1))
				.executes(context -> onVillage(context, false, CivCommands::demolishBuilding))))
			.then(Commands.literal("list").executes(context -> onVillage(context, false, CivCommands::listBuildings)));
	}

	private static CompletableFuture<Suggestions> suggestBuildings(CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder) {
		return SharedSuggestionProvider.suggest(
			CivServer.get(context.getSource().getServer()).definitions().all().stream().map(BuildingDefinition::id),
			builder);
	}

	private static int place(CommandContext<CommandSourceStack> context, int level) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();
		String id = IdentifierArgument.getId(context, "building").toString();
		Either<String, CivPayloads.PlacementStart> start = PlacementPayloadHandler.start(player, id, level);
		if (start.left().isPresent()) {
			return fail(source, Component.literal(start.left().get()));
		}
		ServerPlayNetworking.send(player, start.right().get());
		return reply(source, Component.translatable("civilizations.command.placing", id));
	}

	private static Component upgradeBuilding(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRight(context, civ, village, Right.BUILD);
		return reply(BuildActions.upgrade(context.getSource().getServer().overworld(), village,
			IntegerArgumentType.getInteger(context, "id")));
	}

	private static Component demolishBuilding(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRight(context, civ, village, Right.BUILD);
		return reply(BuildActions.demolish(context.getSource().getServer().overworld(), village,
			IntegerArgumentType.getInteger(context, "id")));
	}

	private static Component reply(RealmPayloads.ActionResult result) {
		Component text = Component.translatable(result.messageKey(), result.args().toArray());
		if (!result.ok()) {
			throw new Refusal(text);
		}
		return text;
	}

	private static Component listBuildings(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		Village shown = knownView(context, civ, village).village();
		List<String> lines = new ArrayList<>();
		for (Building b : shown.buildings) {
			lines.add("#" + b.id() + " " + b.definitionId() + " L" + b.level());
		}
		for (ConstructionJob job : shown.constructionQueue) {
			lines.add("job " + job.id + " " + job.type + " " + job.nextIndex() + "/" + job.items().size());
		}
		return lines.isEmpty() ? Component.translatable("civilizations.command.no_buildings")
			: Component.literal(String.join("\n", lines));
	}

	private static Component finishFirstJob(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		return finishJob(civ, village, village.constructionQueue.isEmpty() ? -1 : village.constructionQueue.get(0).id);
	}

	private static Component finishNamedJob(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		return finishJob(civ, village, IntegerArgumentType.getInteger(context, "job"));
	}

	private static Component finishJob(CivServer civ, Village village, int jobId) {
		if (!civ.simulation().finishJob(village, jobId)) {
			throw new Refusal(Component.translatable("civilizations.command.no_such_job"));
		}
		civ.rushedSites().add(village.id);
		return Component.translatable("civilizations.command.build_finished", jobId);
	}

	private static int setLabourSpeed(CommandContext<CommandSourceStack> context) {
		double multiplier = DoubleArgumentType.getDouble(context, "multiplier");
		CivServer.get(context.getSource().getServer()).simulation().setLabourMultiplier(multiplier);
		return reply(context.getSource(), Component.translatable("civilizations.command.build_speed", multiplier));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> citizen() {
		LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn")
			.executes(context -> onVillage(context, false, (c, civ, village) -> spawnCitizen(c, civ, village, null)));
		for (Job job : Job.values()) {
			spawn.then(Commands.literal(job.name().toLowerCase(Locale.ROOT))
				.executes(context -> onVillage(context, false, (c, civ, village) -> spawnCitizen(c, civ, village, job))));
		}
		LiteralArgumentBuilder<CommandSourceStack> list = Commands.literal("list")
			.executes(context -> onVillage(context, false, CivCommands::listCitizens))
			.then(villageArgument().executes(context -> onVillage(context, true, CivCommands::listCitizens)));
		RequiredArgumentBuilder<CommandSourceStack, Integer> job = Commands.argument("citizenId", IntegerArgumentType.integer());
		for (String name : jobNames()) {
			job.then(Commands.literal(name)
				.executes(context -> onVillage(context, false, (c, civ, village) -> setJob(village, civ, c, name)))
				.then(villageArgument().executes(context -> onVillage(context, true,
					(c, civ, village) -> setJob(village, civ, c, name)))));
		}
		return Commands.literal("citizen").then(spawn).then(list).then(Commands.literal("job").then(job));
	}

	private static List<String> jobNames() {
		List<String> names = new ArrayList<>();
		for (Job job : Job.values()) {
			names.add(job.name().toLowerCase(Locale.ROOT));
		}
		names.add("auto");
		return names;
	}

	private static Component listCitizens(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		Village shown = knownView(context, civ, village).village();
		StringBuilder lines = new StringBuilder();
		shown.citizens.stream().sorted(java.util.Comparator.comparingInt(c -> c.id)).forEach(c -> {
			if (lines.length() > 0) {
				lines.append('\n');
			}
			lines.append('#').append(c.id).append(' ').append(c.name).append(' ')
				.append(c.job.name().toLowerCase(Locale.ROOT));
			if (c.jobOverride != null) {
				lines.append(" (override)");
			}
			lines.append(c.child ? " child" : "").append(c.striking ? " striking" : "").append(c.dead ? " dead" : "");
			lines.append(" home ").append(c.homeBuildingId == null ? "none" : "#" + c.homeBuildingId);
			lines.append(" body ").append(CitizenReports.where(civ, context.getSource().getServer().overworld(), shown, c));
		});
		return lines.length() == 0 ? Component.translatable("civilizations.command.no_citizens")
			: Component.literal(lines.toString());
	}

	private static Component setJob(Village village, CivServer civ, CommandContext<CommandSourceStack> context,
			String jobName) {
		int id = IntegerArgumentType.getInteger(context, "citizenId");
		Citizen citizen = village.citizens.stream().filter(c -> c.id == id).findFirst()
			.orElseThrow(() -> new Refusal(Component.translatable("civilizations.command.no_citizen", id)));
		Job job = jobName.equals("auto") ? null : Job.valueOf(jobName.toUpperCase(Locale.ROOT));
		if (job != null && !JobAssigner.allowed(citizen, job)) {
			throw new Refusal(Component.translatable("civilizations.command.no_trade_data"));
		}
		citizen.jobOverride = job;
		JobAssigner.assign(village);
		return Component.translatable("civilizations.command.citizen_job", citizen.name,
			citizen.job.name().toLowerCase(Locale.ROOT));
	}

	private static Component spawnCitizen(CommandContext<CommandSourceStack> context, CivServer civ, Village village,
			Job job) {
		Citizen citizen = DebugActions.spawnCitizen(village, job, new NameGenerator(village.seed));
		return Component.translatable("civilizations.command.citizen_joined", citizen.name, citizen.id,
			CitizenReports.job(citizen), village.name,
			CitizenReports.where(civ, context.getSource().getServer().overworld(), village, citizen));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> approval() {
		return Commands.literal("approval").then(Commands.literal("set").then(
			Commands.argument("value", DoubleArgumentType.doubleArg(0, 100))
				.executes(context -> onVillage(context, false, CivCommands::setApproval))));
	}

	private static Component setApproval(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		DebugActions.setApproval(village, DoubleArgumentType.getDouble(context, "value"));
		return Component.translatable("civilizations.command.approval", String.format(Locale.ROOT, "%.1f", village.approval.value()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> debug() {
		return Commands.literal("debug")
			.then(Commands.literal("village").executes(CivCommands::toggleOverlay))
			.then(Commands.literal("builder").executes(CivCommands::toggleBuilderDebug))
			.then(Commands.literal("rail").executes(CivCommands::toggleRailDebug))
			.then(Commands.literal("resource_lands").executes(CivCommands::toggleResourceLandDebug))
			.then(BattleCommands.battle())
			.then(CraftCommands.craft())
			.then(Commands.literal("eye").executes(CivCommands::debugEye))
			.then(Commands.literal("structures").executes(CivCommands::placeStructureGallery))
			.then(Commands.literal("structure").executes(CivCommands::placeStructureGallery))
			.then(Commands.literal("vehicles").executes(DebugCraftCommands::giveAll))
			.then(Commands.literal("everything").executes(CivCommands::unlockEverything))
			.then(Commands.literal("rail_plan").then(Commands.argument("fromNode", IntegerArgumentType.integer(1))
				.then(Commands.argument("toNode", IntegerArgumentType.integer(1))
					.executes(CivCommands::debugRailPlan))));
	}


	private static int debugEye(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();
		ArmorStand stand = new ArmorStand(player.level(), player.getX() + 280.0, player.getY() + 20.0, player.getZ());
		stand.setNoGravity(true);
		player.level().addFreshEntity(stand);
		RemoteView.startTimed(player, stand, 200, true);
		source.sendSuccess(() -> Component.translatable("civilizations.command.debug_eye"), false);
		return 1;
	}

	private static int unlockEverything(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		boolean on = civ.toggleDebugEverything();
		if (on) {
			Roles.kingdomOf(civ.state(), new PlayerRef(source.getPlayerOrException().getUUID())).ifPresent(kingdom -> {
				Research.finishAll(civ.state(), CivilizationsMod.TOPICS.tree(), kingdom);
				civ.markDirty();
				source.sendSuccess(() -> Component.translatable("civilizations.command.research_unlocked"), false);
			});
		}
		source.sendSuccess(() -> Component.translatable(on
			? "civilizations.command.debug_everything_on"
			: "civilizations.command.debug_everything_off"), false);
		return 1;
	}

	private static int placeStructureGallery(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();
		StructureGallery.Result result = StructureGallery.place(player.level(), player.blockPosition().offset(3, -1, 3));
		return reply(source, Component.translatable("civilizations.command.structures_placed", result.placed(),
			result.from().toShortString(), result.to().toShortString()));
	}

	private static int debugRailPlan(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		return reply(source, RailPlanDebug.start(source.getPlayerOrException(),
			IntegerArgumentType.getInteger(context, "fromNode"), IntegerArgumentType.getInteger(context, "toNode")));
	}

	private static int toggleRailDebug(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		boolean enabled = RailDebug.toggle(source.getPlayerOrException());
		return reply(source, Component.translatable(enabled
			? "civilizations.command.rail_debug_on"
			: "civilizations.command.rail_debug_off"));
	}

	private static int toggleResourceLandDebug(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		boolean enabled = ResourceLandDebug.toggle(source.getPlayerOrException());
		return reply(source, Component.translatable(enabled
			? "civilizations.command.land_debug_on"
			: "civilizations.command.land_debug_off"));
	}

	private static int toggleBuilderDebug(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		boolean enabled = BuilderDebug.toggle(source.getPlayerOrException());
		return reply(source, Component.translatable(enabled
			? "civilizations.command.builder_debug_on"
			: "civilizations.command.builder_debug_off"));
	}

	private static int toggleOverlay(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();
		Set<UUID> watchers = CivServer.get(source.getServer()).overlayPlayers();
		boolean enabled = watchers.add(player.getUUID());
		if (!enabled) {
			watchers.remove(player.getUUID());
		}
		return reply(source, Component.translatable(enabled
			? "civilizations.command.overlay_on"
			: "civilizations.command.overlay_off"));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, Integer> villageArgument() {
		return Commands.argument("village", IntegerArgumentType.integer(1)).suggests(CivCommands::suggestVillages);
	}

	private static CompletableFuture<Suggestions> suggestVillages(CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder) {
		return SharedSuggestionProvider.suggest(
			CivServer.get(context.getSource().getServer()).state().villages.stream().map(v -> String.valueOf(v.id)),
			builder);
	}

	private static int onVillage(CommandContext<CommandSourceStack> context, boolean explicit, VillageAction action)
			throws CommandSyntaxException {
		return onVillage(context, explicit, true, action);
	}

	private static int onVillage(CommandContext<CommandSourceStack> context, boolean explicit, boolean ruledFirst,
			VillageAction action) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		Optional<Village> village = explicit
			? Villages.byId(civ.state(), IntegerArgumentType.getInteger(context, "village"))
			: defaultVillage(civ, source, ruledFirst);
		if (village.isEmpty()) {
			return fail(source, explicit
				? Component.translatable("civilizations.command.no_village_with_id", IntegerArgumentType.getInteger(context, "village"))
				: Component.translatable("civilizations.command.no_village_nearby"));
		}
		try {
			Component reply = action.apply(context, civ, village.get());
			civ.markDirty();
			return reply(source, reply);
		} catch (Refusal refusal) {
			return fail(source, refusal.reason);
		} catch (IllegalStateException failed) {
			return fail(source, Component.literal(String.valueOf(failed.getMessage())));
		}
	}

	private static Optional<Village> defaultVillage(CivServer civ, CommandSourceStack source, boolean ruledFirst) {
		ServerPlayer player = source.getPlayer();
		Optional<Village> ruled = player == null || !ruledFirst
			? Optional.empty()
			: Villages.ruledBy(civ.state(), new PlayerRef(player.getUUID()), Positions.toPos(player.blockPosition()));
		return ruled.or(() -> Villages.containing(
			civ.state(), Positions.toPos(BlockPos.containing(source.getPosition()))));
	}

	private static int reply(CommandSourceStack source, Component message) {
		source.sendSuccess(() -> message, false);
		return 1;
	}

	private static int fail(CommandSourceStack source, Component message) {
		source.sendFailure(message);
		return 0;
	}
}
