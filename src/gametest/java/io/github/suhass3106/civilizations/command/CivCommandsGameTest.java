package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.village.VillagerConversion;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.phys.Vec3;

public final class CivCommandsGameTest {
	private static final BlockPos CENTRE = new BlockPos(2, 1, 2);
	private static final int DAY = 24000;
	private static final int SETTLE_TICKS = 2;
	private static final int FIRST_ID = 9101;

	private static ServerPlayer player(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(context.absolutePos(CENTRE)));
		return player;
	}

	private static CommandSourceStack gamemaster(ServerPlayer player) {
		return player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
	}

	private static CivServer civ(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer());
	}

	private static Village villageAtCentre(GameTestHelper context, int id) {
		BlockPos centre = context.absolutePos(CENTRE);
		Village village = new Village(id, "Test village " + id, new Pos(centre.getX(), centre.getY(), centre.getZ()), 7L);
		civ(context).state().villages.add(village);
		return village;
	}

	private static Village ruledVillageWithBuilders(GameTestHelper context, int id) {
		Village village = villageAtCentre(context, id);
		village.status = Village.Status.RULED;
		village.buildRadius = civ(context).config().initialBuildRadius();
		for (int i = 0; i < 2; i++) {
			Citizen builder = new Citizen(village.newId(), "Builder " + i, false, false);
			builder.job = Job.BUILDER;
			builder.jobOverride = Job.BUILDER;
			village.citizens.add(builder);
		}
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		CivWorldState state = civ(context).state();
		state.villages.remove(village);
		state.kingdoms.removeIf(kingdom -> kingdom.villageIds.contains(village.id));
	}

	private static int run(GameTestHelper context, CommandSourceStack source, String command) throws CommandSyntaxException {
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	private static Holder<WorldClock> overworldClock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	@GameTest(setupTicks = 0)
	public void unknownVillageGivesMessageNotCrash(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		CivWorldState before = civ(context).state().copy();
		int result = run(context, gamemaster(player), "civ treasury add 5 99");
		context.assertValueEqual(result, 0, "command result");
		context.assertValueEqual(civ(context).state(), before, "state after the refused command");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void crownThenTreasury(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID);
		try {
			run(context, gamemaster(player), "civ crown");
			context.assertTrue(village.status == Village.Status.RULED, "the village is ruled");
			context.assertValueEqual(village.treasury.balance(), civ(context).config().coronationGrant(), "treasury after crowning");
			context.assertTrue(
				civ(context).state().kingdoms.stream().anyMatch(k -> k.rulers.contains(new PlayerRef(player.getUUID()))),
				"the player rules a kingdom");
			long granted = village.treasury.balance();
			run(context, gamemaster(player), "civ treasury add 50");
			context.assertValueEqual(village.treasury.balance(), granted + 50, "treasury after the deposit");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void crownDiscoversTheVillageFromItsBell(GameTestHelper context) {
		context.setBlock(CENTRE, Blocks.BELL);
		ServerPlayer player = player(context);
		context.startSequence()
			.thenWaitUntil(() -> context.assertTrue(
				context.getLevel().getPoiManager()
					.findClosest(holder -> holder.is(PoiTypes.MEETING), context.absolutePos(CENTRE), 1, PoiManager.Occupancy.ANY)
					.isPresent(),
				"the bell point of interest exists"))
			.thenExecute(() -> crownFromBell(context, player))
			.thenSucceed();
	}

	private static void crownFromBell(GameTestHelper context, ServerPlayer player) {
		BlockPos bell = context.absolutePos(CENTRE);
		Pos centre = new Pos(bell.getX(), bell.getY(), bell.getZ());
		try {
			context.assertValueEqual(civ(context).state().villages.stream().filter(v -> v.centre.equals(centre)).count(), 0L,
				"villages known before the command");
			int result = runUnchecked(context, gamemaster(player), "civ crown");
			context.assertValueEqual(result, 1, "crown result");
			context.assertTrue(
				civ(context).state().villages.stream()
					.anyMatch(v -> v.centre.equals(centre) && v.status == Village.Status.RULED),
				"the village at the bell is ruled");
		} finally {
			CivWorldState state = civ(context).state();
			state.villages.removeIf(v -> v.centre.equals(centre));
			state.kingdoms.removeIf(kingdom -> kingdom.rulers.contains(new PlayerRef(player.getUUID())));
		}
	}

	private static int runUnchecked(GameTestHelper context, CommandSourceStack source, String command) {
		try {
			return run(context, source, command);
		} catch (CommandSyntaxException failure) {
			throw new IllegalStateException(failure);
		}
	}

	@GameTest(setupTicks = 0)
	public void treasuryAddThatWouldOverflowIsRefused(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 8);
		try {
			village.treasury.deposit(Long.MAX_VALUE - 1);
			context.assertValueEqual(run(context, gamemaster(player), "civ treasury add 5"), 0, "result of the overflowing add");
			context.assertValueEqual(village.treasury.balance(), Long.MAX_VALUE - 1, "treasury after the refused add");
			context.assertValueEqual(run(context, gamemaster(player), "civ treasury add 1"), 1, "result of the fitting add");
			context.assertValueEqual(village.treasury.balance(), Long.MAX_VALUE, "treasury after the fitting add");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(environment = "civilizations:sim_advance", setupTicks = 0)
	public void simAdvanceThreeDaysReachesTheTarget(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		long before = civ(context).state().lastTick;
		run(context, gamemaster(player), "civ sim advance 3 days");
		long moved = civ(context).state().lastTick - before;
		context.assertTrue(moved >= 3L * DAY, "advanced " + moved);
		context.succeed();
	}

	@GameTest(setupTicks = 200)
	public void simAdvanceOneDayCollectsTaxesOnce(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 1);
		try {
			CivWorldState expected = civ(context).state().copy();
			long balanceBefore = village.treasury.balance();
			run(context, gamemaster(player), "civ sim advance 1 days");
			CivWorldState actual = civ(context).state();
			new Simulation(civ(context).config()).advance(expected, actual.lastTick);
			Village expectedVillage = expected.villages.stream().filter(v -> v.id == village.id).findFirst().orElseThrow();
			context.assertValueEqual(village, expectedVillage, "village after one day");
			context.assertTrue(village.treasury.balance() > balanceBefore, "treasury went up");
			context.assertValueEqual(village.treasury.balance() - balanceBefore, expectedVillage.treasury.balance() - balanceBefore, "one day of taxes");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 100)
	public void pauseStopsDailySteps(GameTestHelper context) throws CommandSyntaxException {
		MinecraftServer server = context.getLevel().getServer();
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 2);
		long balanceBefore = village.treasury.balance();
		run(context, gamemaster(player), "civ sim pause");
		server.clockManager().addTicks(overworldClock(server), DAY);
		context.runAfterDelay(SETTLE_TICKS, () -> {
			try {
				context.assertValueEqual(village.treasury.balance(), balanceBefore, "treasury while paused");
				run(context, gamemaster(player), "civ sim resume");
			} catch (CommandSyntaxException e) {
				throw new IllegalStateException(e);
			} finally {
				civ(context).clock().resume();
			}
			context.runAfterDelay(SETTLE_TICKS, () -> {
				try {
					context.assertValueEqual(village.treasury.balance(), balanceBefore, "treasury after resuming");
				} finally {
					civ(context).clock().resume();
					forget(context, village);
				}
				context.succeed();
			});
		});
	}

	@GameTest(setupTicks = 0)
	public void buildFinishRegistersBuilding(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 3);
		try {
			Pos origin = village.centre.offset(4, 0, 4);
			Building house = new Building(1, Building.HOUSE, 1, origin, 0, Set.of(origin, origin.offset(1, 0, 0)), false, 2, 0);
			WorkItem item = new WorkItem(WorkKind.PLACE, origin, "minecraft:oak_planks", 5.0);
			village.constructionQueue.add(new ConstructionJob(3, ConstructionJob.Type.BUILD, house, Effects.NONE, List.of(item)));
			context.assertValueEqual(run(context, gamemaster(player), "civ build finish 77"), 0, "result for a missing job");
			context.assertTrue(village.buildings.isEmpty(), "no building after a missing job");
			context.assertValueEqual(run(context, gamemaster(player), "civ build finish"), 1, "result for the first job");
			context.assertTrue(village.buildings.contains(house), "the building is registered");
			context.assertTrue(village.constructionQueue.isEmpty(), "the queue is empty");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void citizenSpawnAddsBuilder(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 4);
		try {
			int before = village.citizens.size();
			run(context, gamemaster(player), "civ citizen spawn builder");
			context.assertValueEqual(village.citizens.size(), before + 1, "citizen count");
			Citizen spawned = village.citizens.get(village.citizens.size() - 1);
			context.assertTrue(spawned.job == Job.BUILDER, "the new citizen is a builder");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void citizenReportGivesJobAndSpawnSpotNearTheBell(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 14);
		try {
			run(context, gamemaster(player), "civ citizen spawn builder");
			Citizen spawned = village.citizens.get(village.citizens.size() - 1);
			String where = CitizenReports.where(civ(context), context.getLevel(), village, spawned);
			context.assertTrue(where.startsWith("missing, spawns near "), "report before the body exists: " + where);
			String[] numbers = where.substring("missing, spawns near ".length()).split(" ");
			double distance = Math.hypot(Integer.parseInt(numbers[0]) - village.centre.x(),
				Integer.parseInt(numbers[2]) - village.centre.z());
			context.assertTrue(distance <= 6, "spawn spot is near the bell: " + where);
			context.assertValueEqual(CitizenReports.job(spawned), "builder", "reported job");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void citizenReportOfADeadCitizenSaysDead(GameTestHelper context) {
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 16);
		try {
			Citizen dead = village.citizens.get(0);
			dead.dead = true;
			context.assertValueEqual(CitizenReports.where(civ(context), context.getLevel(), village, dead), "dead", "report");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void citizenReportDoesNotLoadChunks(GameTestHelper context) {
		BlockPos far = context.absolutePos(new BlockPos(6000, 1, 6000));
		Village village = new Village(FIRST_ID + 17, "Far village", new Pos(far.getX(), far.getY(), far.getZ()), 7L);
		village.status = Village.Status.RULED;
		civ(context).state().villages.add(village);
		try {
			Citizen citizen = new Citizen(village.newId(), "Far", false, false);
			village.citizens.add(citizen);
			String where = CitizenReports.where(civ(context), context.getLevel(), village, citizen);
			context.assertTrue(where.startsWith("missing, spawn area not loaded"), "report: " + where);
			context.assertTrue(context.getLevel().getChunkSource().getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null,
				"the chunk stays unloaded");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void villagerRecordsFollowEntityIdAndProfession(GameTestHelper context) {
		Village village = villageAtCentre(context, FIRST_ID + 6);
		village.nextId = 5;
		Villager adult = context.spawn(EntityTypes.VILLAGER, CENTRE);
		Villager baby = context.spawn(EntityTypes.VILLAGER, CENTRE);
		baby.setBaby(true);
		Villager nitwit = context.spawn(EntityTypes.VILLAGER, CENTRE);
		nitwit.setVillagerData(nitwit.getVillagerData()
			.withProfession(context.getLevel().registryAccess(), VillagerProfession.NITWIT));
		Villager farmer = context.spawn(EntityTypes.VILLAGER, CENTRE);
		farmer.setVillagerData(farmer.getVillagerData()
			.withProfession(context.getLevel().registryAccess(), VillagerProfession.FARMER));
		try {
			List<Citizen> records = VillagerConversion.prepare(context.getLevel(), village, civ(context).config(), 16).stream()
				.map(VillagerConversion.Pending::record).toList();
			context.assertValueEqual(records.size(), 4, "record count");
			List<Villager> byId = List.of(adult, baby, nitwit, farmer).stream()
				.sorted(Comparator.comparingInt(Villager::getId)).toList();
			for (int i = 0; i < records.size(); i++) {
				Villager villager = byId.get(i);
				Citizen record = records.get(i);
				context.assertValueEqual(record.id, 5 + i, "record id");
				context.assertValueEqual(record.child, villager == baby, "child flag");
				context.assertValueEqual(record.nitwit, villager == nitwit, "nitwit flag");
				context.assertValueEqual(record.job, villager == farmer ? Job.TRADER : Job.IDLE, "record job");
			}
			context.assertValueEqual(village.nextId, 5, "village id counter is untouched");
		} finally {
			forget(context, village);
			List.of(adult, baby, nitwit, farmer).forEach(Villager::discard);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void overlayToggleAndRenderDoNotFail(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 7);
		CivServer civ = civ(context);
		try {
			Pos origin = village.centre.offset(4, 0, 4);
			Building house = new Building(1, Building.HOUSE, 1, origin, 0, Set.of(origin, origin.offset(1, 0, 0)), false, 2, 0);
			village.buildings.add(house);
			WorkItem item = new WorkItem(WorkKind.PLACE, origin, "minecraft:oak_planks", 5.0);
			village.constructionQueue.add(new ConstructionJob(3, ConstructionJob.Type.BUILD, house, Effects.NONE, List.of(item)));
			context.assertValueEqual(run(context, gamemaster(player), "civ debug village"), 1, "toggle on result");
			context.assertTrue(civ.overlayPlayers().contains(player.getUUID()), "the player is in the overlay set");
			DebugOverlay.render(context.getLevel().getServer());
			run(context, gamemaster(player), "civ debug village");
			context.assertTrue(!civ.overlayPlayers().contains(player.getUUID()), "the player left the overlay set");
		} finally {
			civ.overlayPlayers().remove(player.getUUID());
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void noVillageNearbyIsRed(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		player.setPos(player.getX() + 100000, player.getY(), player.getZ());
		CivWorldState before = civ(context).state().copy();
		context.assertValueEqual(run(context, gamemaster(player), "civ treasury add 5"), 0, "result with no village near");
		context.assertValueEqual(civ(context).state(), before, "state after the refused command");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void consoleSourceNeedsExplicitVillage(GameTestHelper context) throws CommandSyntaxException {
		Village village = villageAtCentre(context, FIRST_ID + 9);
		try {
			CommandSourceStack console = context.getLevel().getServer().createCommandSourceStack()
				.withPosition(new Vec3(1_000_000, 64, 1_000_000));
			context.assertValueEqual(run(context, console, "civ treasury add 5"), 0, "result without a village argument");
			context.assertValueEqual(village.treasury.balance(), 0L, "treasury untouched");
			context.assertValueEqual(run(context, console, "civ treasury add 5 " + village.id), 1, "result with an explicit village");
			context.assertValueEqual(village.treasury.balance(), 5L, "treasury after the explicit deposit");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void repSetAndAdd(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 10);
		try {
			PlayerRef ref = new PlayerRef(player.getUUID());
			run(context, gamemaster(player), "civ rep set " + village.id + " 40");
			context.assertValueEqual(village.reputation.get(ref), 40, "reputation after set");
			run(context, gamemaster(player), "civ rep add " + village.id + " 5");
			context.assertValueEqual(village.reputation.get(ref), 45, "reputation after add");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void approvalSet(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 11);
		try {
			context.assertValueEqual(run(context, gamemaster(player), "civ approval set 33"), 1, "result");
			context.assertValueEqual(village.approval.value(), 33.0, "approval");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(environment = "civilizations:sim_advance", setupTicks = 0)
	public void advanceWithTicksMovesTheClock(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		long before = civ(context).clock().simTime(context.getLevel().getOverworldClockTime());
		context.assertValueEqual(run(context, gamemaster(player), "civ sim advance 40 ticks"), 1, "result");
		long after = civ(context).clock().simTime(context.getLevel().getOverworldClockTime());
		context.assertTrue(after - before >= 40, "the clock moved " + (after - before));
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void advanceOverLimitIsRefused(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		CivWorldState before = civ(context).state().copy();
		context.assertValueEqual(run(context, gamemaster(player), "civ sim advance 366 days"), 0, "result");
		context.assertValueEqual(civ(context).state(), before, "state after the refused advance");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void explicitVillageIdIgnoresPosition(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 12);
		try {
			player.setPos(player.getX() + 500, player.getY(), player.getZ());
			context.assertValueEqual(run(context, gamemaster(player), "civ treasury add 7 " + village.id), 1, "result");
			context.assertValueEqual(village.treasury.balance(), 7L, "treasury");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void crownWhileRulingGivesReason(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village first = villageAtCentre(context, FIRST_ID + 13);
		Village second = null;
		try {
			run(context, gamemaster(player), "civ crown " + first.id);
			context.assertTrue(first.status == Village.Status.RULED, "the first village is ruled");
			player.setPos(player.getX() + 100, player.getY(), player.getZ());
			BlockPos here = player.blockPosition();
			second = new Village(FIRST_ID + 14, "Test village second", new Pos(here.getX(), here.getY(), here.getZ()), 7L);
			civ(context).state().villages.add(second);
			context.assertValueEqual(run(context, gamemaster(player), "civ crown"), 0, "result");
			context.assertTrue(second.status == Village.Status.UNCLAIMED, "the second village is still unclaimed");
		} finally {
			forget(context, first);
			if (second != null) {
				forget(context, second);
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void overlayIsCapped(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 15);
		try {
			Set<Pos> row = new java.util.HashSet<>();
			for (int i = 0; i < 400; i++) {
				row.add(village.centre.offset(i, 0, 0));
			}
			village.buildings.add(new Building(1, Building.HOUSE, 1, village.centre, 0, row, false, 2, 0));
			int emitted = DebugOverlay.renderFor(civ(context), player);
			context.assertValueEqual(emitted, civ(context).overlayMaxParticlesPerTick(), "particles in one tick");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void levelZeroSourceIsRefused(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 5);
		try {
			CommandSourceStack refused = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.ALL);
			boolean thrown = false;
			try {
				run(context, refused, "civ crown");
			} catch (CommandSyntaxException e) {
				thrown = true;
			}
			context.assertTrue(thrown, "the command is not available");
			context.assertTrue(village.status == Village.Status.UNCLAIMED, "the village is still unclaimed");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void buyTrainOnAbandonedEdgeIsRefused(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 16);
		RailNetwork rail = civ(context).state().rail;
		RailNode from = new RailNode(rail.newId(), new Vec3d(0, 64, 0), CardinalDir.EAST, village.id, 1);
		RailNode to = new RailNode(rail.newId(), new Vec3d(40, 64, 0), CardinalDir.WEST, village.id, 2);
		RailEdge edge = new RailEdge(rail.newId(), EdgeKind.MAIN, from.id(), to.id(),
			List.of(CubicBezier3D.line(from.position(), to.position())));
		edge.ownerVillageId = village.id;
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = 20;
		rail.nodes.add(from);
		rail.nodes.add(to);
		rail.edges.add(edge);
		try {
			run(context, gamemaster(player), "civ crown " + village.id);
			RailOrders.cancel(civ(context).state(), edge.id);
			context.assertValueEqual(edge.status, EdgeStatus.ABANDONED, "abandoned status");
			int result = run(context, gamemaster(player), "civ rail train buy " + edge.id + " L");
			context.assertValueEqual(result, 0, "buy train refused");
			context.assertTrue(rail.trains.stream().noneMatch(t -> t.mainEdgeId == edge.id), "no train bought");
		} finally {
			rail.edges.remove(edge);
			rail.nodes.remove(from);
			rail.nodes.remove(to);
			forget(context, village);
		}
		context.succeed();
	}
}
