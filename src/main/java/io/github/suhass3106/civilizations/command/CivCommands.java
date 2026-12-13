package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.datafixers.util.Either;
import io.github.suhass3106.civilizations.construction.LegacyScan;
import io.github.suhass3106.civilizations.construction.PlacementService;
import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.growth.GrowthService;
import io.github.suhass3106.civilizations.network.CivPayloads;
import io.github.suhass3106.civilizations.sim.growth.GrowthNeeds;
import io.github.suhass3106.civilizations.network.PlacementPayloadHandler;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.ConstructionOrders;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.server.level.ServerLevel;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.village.VillagerConversion;
import net.minecraft.core.BlockPos;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TimeDriver;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class CivCommands {
	private static final long MAX_ADVANCE_DAYS = 365;
	private static final long MAX_ADVANCE_TICKS = MAX_ADVANCE_DAYS * Simulation.DAY_TICKS;
	private static final double MAX_LABOUR_MULTIPLIER = 100;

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
			.then(sim())
			.then(build())
			.then(citizen())
			.then(approval())
			.then(growth())
			.then(debug()));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> growth() {
		return Commands.literal("growth")
			.then(villageLiteral("on", (context, civ, village) -> setGrowth(village, true)))
			.then(villageLiteral("off", (context, civ, village) -> setGrowth(village, false)))
			.then(villageLiteral("status", CivCommands::growthStatus))
			.then(villageLiteral("now", CivCommands::growNow));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> villageLiteral(String name, VillageAction action) {
		return Commands.literal(name)
			.executes(context -> onVillage(context, false, action))
			.then(villageArgument().executes(context -> onVillage(context, true, action)));
	}

	private static void requireRuled(Village village) {
		if (village.status != Village.Status.RULED) {
			throw new Refusal(Component.translatable("civilizations.command.growth_unclaimed", village.name));
		}
	}

	private static Component setGrowth(Village village, boolean on) {
		requireRuled(village);
		village.autoGrowth = on;
		return Component.translatable(on ? "civilizations.command.growth_on" : "civilizations.command.growth_off");
	}

	private static Component growthStatus(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRuled(village);
		return Component.translatable("civilizations.command.growth_status",
			village.autoGrowth ? "on" : "off",
			village.need == null ? "none" : village.need.name().toLowerCase(Locale.ROOT),
			village.growthJobId == null ? "none" : "#" + village.growthJobId,
			civ.config().growthReserve());
	}

	private static Component growNow(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		requireRuled(village);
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
		PlayerRef player = new PlayerRef(context.getSource().getPlayerOrException().getUUID());
		int value = IntegerArgumentType.getInteger(context, "value");
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		if (replace) {
			DebugActions.setReputation(village, player, value, day);
		} else {
			DebugActions.addReputation(village, player, value, day);
		}
		return Component.translatable("civilizations.command.reputation", village.name, village.reputation.getOrDefault(player, 0));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> crown() {
		return Commands.literal("crown")
			.executes(context -> onVillage(context, false, false, CivCommands::crownVillage))
			.then(villageArgument().executes(context -> onVillage(context, true, CivCommands::crownVillage)));
	}

	private static Component crownVillage(CommandContext<CommandSourceStack> context, CivServer civ, Village village)
			throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerLevel level = source.getServer().overworld();
		List<VillagerConversion.Pending> pending = VillagerConversion.prepare(level, village, civ.config(),
			civ.discoveryRadius());
		try {
			DebugActions.crown(
				civ.state(),
				village,
				new PlayerRef(source.getPlayerOrException().getUUID()),
				pending.stream().map(VillagerConversion.Pending::record).toList(),
				civ.config());
		} catch (IllegalStateException refused) {
			throw new Refusal(Component.literal(String.valueOf(refused.getMessage())));
		}
		VillagerConversion.replace(level, village, pending);
		civ.simulation().registerLegacy(village, LegacyScan.pieces(level, village, civ));
		Homes.assign(village);
		return Component.translatable("civilizations.command.crowned", village.name, village.citizens.size(),
			village.buildings.size());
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
		long target = civ.clock().simTime(source.getServer().overworld().getOverworldClockTime());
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

	private static Building building(Village village, int id) {
		return village.buildings.stream()
			.filter(b -> b.id() == id)
			.findFirst()
			.orElseThrow(() -> new Refusal(Component.translatable("civilizations.command.no_such_building", id)));
	}

	private static Refusal refusal(List<Invalid> problems) {
		return new Refusal(Component.translatable("civilizations.invalid." + problems.get(0).name().toLowerCase(Locale.ROOT)));
	}

	private static Component upgradeBuilding(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		Building building = building(village, IntegerArgumentType.getInteger(context, "id"));
		BuildingDefinition definition = civ.definitions().get(building.definitionId()).orElseThrow(
			() -> new Refusal(Component.translatable("civilizations.command.unknown_definition", building.definitionId())));
		if (building.legacy() || building.level() >= definition.levels().size()) {
			throw refusal(List.of(Invalid.NOT_UPGRADABLE));
		}
		ServerLevel level = context.getSource().getServer().overworld();
		PlacedTemplate from = placed(civ, definition, building.level(), building);
		PlacedTemplate to = placed(civ, definition, building.level() + 1, building);
		ConstructionOrders.Result result = ConstructionOrders.upgrade(village, building, definition, from, to,
			new WorldTerrain(level), civ.roads().network(level, village), civ.state().villages, civ.config());
		return ordered(result, "civilizations.command.upgrade_ordered", building.id());
	}

	private static PlacedTemplate placed(CivServer civ, BuildingDefinition definition, int level, Building building) {
		String id = definition.levels().get(level - 1).template();
		return civ.templates().get(id, building.rotation()).map(t -> t.at(building.origin()))
			.orElseThrow(() -> new Refusal(Component.translatable("civilizations.command.template_missing", id)));
	}

	private static Component demolishBuilding(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		Building building = building(village, IntegerArgumentType.getInteger(context, "id"));
		ServerLevel level = context.getSource().getServer().overworld();
		ConstructionOrders.Result result = ConstructionOrders.demolish(village, building,
			PlacementService.blocksOf(level, village, building), civ.config());
		return ordered(result, "civilizations.command.demolish_ordered", building.id());
	}

	private static Component ordered(ConstructionOrders.Result result, String key, int buildingId) {
		return switch (result) {
			case ConstructionOrders.Ordered ordered -> Component.translatable(key, buildingId, ordered.jobIds().get(0));
			case ConstructionOrders.Rejected rejected -> throw refusal(rejected.problems());
		};
	}

	private static Component listBuildings(CommandContext<CommandSourceStack> context, CivServer civ, Village village) {
		List<String> lines = new ArrayList<>();
		for (Building b : village.buildings) {
			lines.add("#" + b.id() + " " + b.definitionId() + " L" + b.level() + (b.legacy() ? " legacy" : ""));
		}
		for (ConstructionJob job : village.constructionQueue) {
			lines.add("job " + job.id + " " + job.type + " " + job.nextIndex() + "/" + job.items().size());
		}
		return Component.literal(lines.isEmpty() ? "no buildings" : String.join("\n", lines));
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
		return Component.translatable("civilizations.command.build_finished", jobId);
	}

	private static int setLabourSpeed(CommandContext<CommandSourceStack> context) {
		double multiplier = DoubleArgumentType.getDouble(context, "multiplier");
		CivServer.get(context.getSource().getServer()).simulation().setLabourMultiplier(multiplier);
		return reply(context.getSource(), Component.translatable("civilizations.command.build_speed", multiplier));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> citizen() {
		LiteralArgumentBuilder<CommandSourceStack> spawn = Commands.literal("spawn")
			.executes(context -> onVillage(context, false, (c, civ, village) -> spawnCitizen(village, null)));
		for (Job job : Job.values()) {
			spawn.then(Commands.literal(job.name().toLowerCase(Locale.ROOT))
				.executes(context -> onVillage(context, false, (c, civ, village) -> spawnCitizen(village, job))));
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
		StringBuilder lines = new StringBuilder();
		village.citizens.stream().sorted(java.util.Comparator.comparingInt(c -> c.id)).forEach(c -> {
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
			lines.append(" body ").append(civ.bodies().body(village.id, c.id).isPresent() ? "loaded" : "missing");
		});
		return Component.literal(lines.length() == 0 ? "no citizens" : lines.toString());
	}

	private static Component setJob(Village village, CivServer civ, CommandContext<CommandSourceStack> context,
			String jobName) {
		int id = IntegerArgumentType.getInteger(context, "citizenId");
		Citizen citizen = village.citizens.stream().filter(c -> c.id == id).findFirst()
			.orElseThrow(() -> new Refusal(Component.translatable("civilizations.command.no_citizen", id)));
		Job job = jobName.equals("auto") ? null : Job.valueOf(jobName.toUpperCase(Locale.ROOT));
		if (job != null && !JobAssigner.allowed(citizen, job)) {
			throw new Refusal(Component.translatable("civilizations.command.nitwit_trader"));
		}
		citizen.jobOverride = job;
		JobAssigner.assign(village);
		return Component.translatable("civilizations.command.citizen_job", citizen.name,
			citizen.job.name().toLowerCase(Locale.ROOT));
	}

	private static Component spawnCitizen(Village village, Job job) {
		Citizen citizen = DebugActions.spawnCitizen(village, job, new NameGenerator(village.seed));
		return Component.translatable("civilizations.command.citizen_joined", citizen.name, village.name);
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
		return Commands.literal("debug").then(Commands.literal("village").executes(CivCommands::toggleOverlay));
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
		}
	}

	private static Optional<Village> defaultVillage(CivServer civ, CommandSourceStack source, boolean ruledFirst) {
		ServerPlayer player = source.getPlayer();
		Optional<Village> ruled = player == null || !ruledFirst
			? Optional.empty()
			: Villages.ruledBy(civ.state(), new PlayerRef(player.getUUID()));
		return ruled.or(() -> ReputationListeners.villageAt(
			source.getLevel(), civ.state(), BlockPos.containing(source.getPosition()), civ.discoveryRadius()));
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
