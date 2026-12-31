package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.news.CutOffNews;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.phys.Vec3;

public final class CivCommandsGameTest {
	private static final BlockPos CENTRE = new BlockPos(2, 1, 2);
	private static final int DAY = 24000;
	private static final int SETTLE_TICKS = 2;
	private static final int FIRST_ID = 9101;
	private static final int ROLES_VILLAGE = 9190;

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
		village.buildRadius = civ(context).config().initialBuildRadius();
		TestKingdoms.npc(civ(context).state(), village);
		return village;
	}

	private static Village ruledVillageWithBuilders(GameTestHelper context, int id) {
		Village village = villageAtCentre(context, id);
		for (int i = 0; i < 2; i++) {
			Citizen builder = new Citizen(village.newId(), "Builder " + i, false, false);
			builder.job = Job.BUILDER;
			builder.jobOverride = Job.BUILDER;
			village.citizens.add(builder);
		}
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		TestKingdoms.remove(civ(context).state(), village);
	}

	private static int run(GameTestHelper context, CommandSourceStack source, String command) throws CommandSyntaxException {
		return context.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
	}

	private static Holder<WorldClock> overworldClock(MinecraftServer server) {
		return server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
	}

	@GameTest(setupTicks = 0)
	public void rulerGivesRolesAndPutsACraftIntoReserve(GameTestHelper context) throws CommandSyntaxException {
		CivWorldState state = civ(context).state();
		ServerPlayer ruler = player(context);
		ServerPlayer friend = player(context);
		PlayerRef friendRef = new PlayerRef(friend.getUUID());
		Village village = villageAtCentre(context, ROLES_VILLAGE);
		Kingdom kingdom = Kingdoms.of(state, village.id).orElseThrow();
		kingdom.rulers.add(new PlayerRef(ruler.getUUID()));
		Army army = Armies.create(state, kingdom.id, "First");
		Craft wagon = new Craft(state.military.newId(), "Wagon", "civilizations:supply_wagon", kingdom.id,
			CraftMotion.at(Vec3d.ZERO, 0));
		state.military.crafts.add(wagon);
		friend.setPos(ruler.position().add(0, 4, 0));
		CommandSourceStack source = gamemaster(ruler).withPosition(friend.position());
		try {
			String at = " @p";
			context.assertValueEqual(run(context, source, "civ army role captain" + at + " " + army.id), 1, "captain");
			context.assertValueEqual(Roles.of(state, kingdom.id, friendRef), Role.CAPTAIN, "role");
			context.assertValueEqual(run(context, gamemaster(friend), "civ army role general" + at), 0, "captain gives a role");
			context.assertValueEqual(run(context, source, "civ army role none" + at), 1, "dismissal");
			context.assertValueEqual(Roles.of(state, kingdom.id, friendRef), Role.NONE, "role after the dismissal");
			context.assertValueEqual(run(context, source, "civ army reserve " + wagon.id), 1, "reserve");
			context.assertTrue(wagon.care.inReserve(), "the wagon is not in reserve");
			context.assertValueEqual(run(context, source, "civ army reserve " + wagon.id), 0, "second reserve");
			context.assertValueEqual(run(context, source, "civ army wake " + wagon.id), 1, "wake");
			context.assertFalse(wagon.care.inReserve(), "the wagon stays in reserve");
		} finally {
			state.military.crafts.remove(wagon);
			Armies.disband(state, army.id);
			Roles.dismiss(state, friendRef);
			forget(context, village);
		}
		context.succeed();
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
			context.assertTrue(Kingdoms.playerRules(civ(context).state(), village), "the village is ruled");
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
	public void stockpileAddWoodFillsOnlyTheFreeSpace(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 30);
		try {
			village.stockpile.setCapacity(village.stockpile.total() + 100);
			long before = village.stockpile.count(Goods.WOOD);
			context.assertValueEqual(run(context, gamemaster(player), "civ stockpile add wood 500"), 1, "add result");
			context.assertValueEqual(village.stockpile.count(Goods.WOOD), before + 100, "wood after the add");
			context.assertValueEqual(run(context, gamemaster(player), "civ stockpile add wood 1"), 0, "full add result");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void crownAtABellOutsideAllVillagesChangesNothing(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		BlockPos bell = context.absolutePos(CENTRE).offset(0, 0, 5000);
		player.setPos(Vec3.atBottomCenterOf(bell));
		context.getLevel().setBlockAndUpdate(bell, Blocks.BELL.defaultBlockState());
		CivWorldState before = civ(context).state().copy();
		context.assertValueEqual(run(context, gamemaster(player), "civ crown"), 0, "crown result");
		context.assertValueEqual(civ(context).state(), before, "state after the refused command");
		context.succeed();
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
			civ(context).simulation().advance(expected, actual.lastTick);
			Village expectedVillage = expected.villages.stream().filter(v -> v.id == village.id).findFirst().orElseThrow();
			context.assertTrue(village.sameContent(expectedVillage), "village after one day");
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
			Building house = new Building(1, Building.HOUSE, 1, origin, 0, Set.of(origin, origin.offset(1, 0, 0)), 2, 0);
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
	public void overlayToggleAndRenderDoNotFail(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 7);
		CivServer civ = civ(context);
		try {
			Pos origin = village.centre.offset(4, 0, 4);
			Building house = new Building(1, Building.HOUSE, 1, origin, 0, Set.of(origin, origin.offset(1, 0, 0)), 2, 0);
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
			Kingdom kingdom = Kingdoms.of(civ(context).state(), village.id).orElseThrow();
			run(context, gamemaster(player), "civ rep set " + village.id + " 40");
			context.assertValueEqual(kingdom.reputation.get(ref), 40, "reputation after set");
			run(context, gamemaster(player), "civ rep add " + village.id + " 5");
			context.assertValueEqual(kingdom.reputation.get(ref), 45, "reputation after add");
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
			context.assertTrue(Kingdoms.playerRules(civ(context).state(), first), "the first village is ruled");
			player.setPos(player.getX() + 100, player.getY(), player.getZ());
			BlockPos here = player.blockPosition();
			second = new Village(FIRST_ID + 14, "Test village second", new Pos(here.getX(), here.getY(), here.getZ()), 7L);
			second.buildRadius = 20;
			TestKingdoms.npc(civ(context).state(), second);
			context.assertValueEqual(run(context, gamemaster(player), "civ crown"), 0, "result");
			context.assertTrue(!Kingdoms.playerRules(civ(context).state(), second), "the second village has no player king");
		} finally {
			forget(context, first);
			if (second != null) {
				forget(context, second);
			}
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void overlayShowsOnlyTheSettlementOfThePlayer(GameTestHelper context) {
		ServerPlayer player = player(context);
		Village village = ruledVillageWithBuilders(context, FIRST_ID + 20);
		try {
			context.assertTrue(DebugOverlay.renderFor(civ(context), player) > 0, "the overlay shows in the settlement");
			player.setPos(player.getX() + 100000, player.getY(), player.getZ());
			context.assertValueEqual(DebugOverlay.renderFor(civ(context), player), 0, "particles outside all settlements");
		} finally {
			forget(context, village);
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
			village.buildings.add(new Building(1, Building.HOUSE, 1, village.centre, 0, row, 2, 0));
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
			context.assertTrue(!Kingdoms.playerRules(civ(context).state(), village), "the village has no player king");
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

	@GameTest(setupTicks = 0)
	public void kingdomListAndInfoCommandsWork(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 17);
		Kingdom kingdom = Kingdoms.of(civ(context).state(), village.id).orElseThrow();
		try {
			int listResult = run(context, gamemaster(player), "civ kingdom list");
			int infoResult = run(context, gamemaster(player), "civ kingdom info " + kingdom.id);
			int missingResult = run(context, gamemaster(player), "civ kingdom info 999999");
			context.assertValueEqual(listResult, 1, "list result");
			context.assertValueEqual(infoResult, 1, "info result");
			context.assertValueEqual(missingResult, 0, "missing info refused");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kingdomCrownCommandCrownsPlayer(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 18);
		try {
			int result = run(context, gamemaster(player), "civ kingdom crown");
			context.assertValueEqual(result, 1, "kingdom crown result");
			context.assertTrue(Kingdoms.playerRules(civ(context).state(), village), "player rules village");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void districtHereCommandWorks(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		WorldSampler plains = new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				return Land.FARMLAND;
			}

			@Override
			public String biome(int x, int z) {
				return "minecraft:plains";
			}

			@Override
			public int naturalY(int x, int z) {
				return 64;
			}

			@Override
			public int roughY(int x, int z) {
				return 64;
			}

			@Override
			public int seaLevel() {
				return 63;
			}
		};
		SettlementSites sites = new SettlementSites(1L, plains);
		ResourceLands lands = new ResourceLands(1L, plains, sites);
		FirstOwners owners = new FirstOwners(1L, sites, lands, false, civ(context).kingdomSettings());
		civ(context).territory().setTestPlan(new WorldPlanView() {
			@Override
			public SettlementSites sites() {
				return sites;
			}

			@Override
			public ResourceLands lands() {
				return lands;
			}

			@Override
			public Deposits deposits() {
				return new Deposits(1L, plains, sites);
			}

			@Override
			public FirstOwners firstOwners() {
				return owners;
			}

			@Override
			public WorldSampler sampler() {
				return plains;
			}
		});
		TestCleanup.onFinish(context, () -> civ(context).territory().setTestPlan(null));
		int result = run(context, gamemaster(player), "civ district here");
		context.assertValueEqual(result, 1, "district here result");
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void reputationGetAndSetCommandsWork(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		Village village = villageAtCentre(context, FIRST_ID + 19);
		Kingdom kingdom = Kingdoms.of(civ(context).state(), village.id).orElseThrow();
		try {
			int setResult = run(context, gamemaster(player),
				"civ reputation set " + kingdom.id + " @s -45");
			context.assertValueEqual(setResult, 1, "reputation set result");
			context.assertValueEqual(kingdom.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0), -45,
				"reputation value");
			int getResult = run(context, gamemaster(player),
				"civ reputation get " + kingdom.id + " @s");
			context.assertValueEqual(getResult, -45, "reputation get result");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void cutOffTownCommandShowsLastSavedReportAndAge(GameTestHelper context) throws CommandSyntaxException {
		ServerPlayer player = player(context);
		CivServer civ = civ(context);
		CivWorldState state = civ.state();
		Village village = villageAtCentre(context, FIRST_ID + 20);
		Kingdom kingdom = Kingdoms.of(state, village.id).orElseThrow();
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		long beforeTick = state.lastTick;
		try {
			village.food = 420;
			state.lastTick = 1000L;
			state.military.records.sieges.put(village.id, new WarRecords.Siege(village.id, 999, 0, 5));
			CutOffNews.step(state, state.lastTick);
			civ.knownVillages().update(state);
			village.food = 15;
			state.lastTick = 4600L;
			List<String> lines = new java.util.ArrayList<>();
			net.minecraft.commands.CommandSource captureSource = new net.minecraft.commands.CommandSource() {
				@Override
				public void sendSystemMessage(net.minecraft.network.chat.Component component) {
					lines.add(component.getString());
				}

				@Override
				public boolean acceptsSuccess() {
					return true;
				}

				@Override
				public boolean acceptsFailure() {
					return true;
				}

				@Override
				public boolean shouldInformAdmins() {
					return false;
				}
			};
			CommandSourceStack spy = new CommandSourceStack(captureSource, new Vec3(-90000, 64, 0),
				player.getRotationVector(), context.getLevel(), LevelBasedPermissionSet.GAMEMASTER,
				player.getScoreboardName(), player.getDisplayName(), context.getLevel().getServer(), player);
			int result = run(context, spy, "civ village " + village.id);
			context.assertValueEqual(result, 1, "civ village result");
			String joined = String.join(" | ", lines);
			context.assertTrue(joined.contains("420"), "expected saved report food 420, got: " + joined);
			context.assertTrue(!joined.contains("food 15"), "must not leak live food 15, got: " + joined);
			context.assertTrue(joined.contains("3"), "expected 3 minutes age, got: " + joined);
		} finally {
			state.military.records.sieges.remove(village.id);
			state.military.reports.remove(village.id);
			state.lastTick = beforeTick;
			civ.knownVillages().update(state);
			forget(context, village);
		}
		context.succeed();
	}
}
