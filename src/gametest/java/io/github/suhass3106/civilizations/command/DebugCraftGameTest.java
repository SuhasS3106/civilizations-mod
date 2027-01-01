package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DebugCraftGameTest {
	private static final int VILLAGE = 9611;
	private static final int AIRCRAFT_ON_THE_CARRIERS = 13;
	private static final String BUILD_JET = "civ army build civilizations:jet_fighter";
	private static final String TRAIN = "civilizations:armoured_train";
	private static final String BUILD_TRAIN = "civ army build " + TRAIN;

	private static void run(GameTestHelper h, ServerPlayer player, String command) {
		CommandSourceStack source = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
		try {
			h.getLevel().getServer().getCommands().getDispatcher().execute(command, source);
		} catch (CommandSyntaxException exception) {
			throw new IllegalStateException(exception);
		}
	}

	private static ServerPlayer player(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(1, 1, 1))));
		return player;
	}

	private static long jetsNear(GameTestHelper h, ServerPlayer player) {
		return h.getLevel().getEntitiesOfClass(CraftBody.class, new AABB(player.blockPosition()).inflate(16)).stream()
			.filter(body -> body.shape().model().equals("civilizations:jet_fighter")).count();
	}

	private static void removeJets(GameTestHelper h, ServerPlayer player) {
		h.getLevel().getEntitiesOfClass(CraftBody.class, new AABB(player.blockPosition()).inflate(16))
			.forEach(CraftBody::discard);
	}

	private static List<CraftBody> trainsNear(GameTestHelper h, ServerPlayer player) {
		return h.getLevel().getEntitiesOfClass(CraftBody.class, new AABB(player.blockPosition()).inflate(16)).stream()
			.filter(body -> body.kind() == CraftKind.RAIL).toList();
	}

	@GameTest
	public void armouredTrainNeedsATrack(GameTestHelper h) {
		ServerPlayer player = player(h);
		CivServer civ = CivServer.get(h.getLevel().getServer());
		run(h, player, "civ debug everything");
		run(h, player, BUILD_TRAIN);
		int withoutRails = trainsNear(h, player).size();
		Vec3d middle = new Vec3d(player.getX() + 2, player.getY(), player.getZ());
		RailEdge edge = new RailEdge(civ.state().rail.newId(), EdgeKind.THROAT, -1, -1,
			List.of(CubicBezier3D.line(middle.add(new Vec3d(0, 0, -30)), middle.add(new Vec3d(0, 0, 30)))));
		edge.status = EdgeStatus.ACTIVE;
		civ.state().rail.edges.add(edge);
		run(h, player, BUILD_TRAIN);
		List<CraftBody> trains = trainsNear(h, player);
		run(h, player, "civ debug everything");
		civ.state().rail.edges.remove(edge);
		civ.state().military.crafts.removeIf(craft -> craft.typeId.equals(TRAIN));
		trains.forEach(CraftBody::discard);
		player.discard();
		h.assertValueEqual(withoutRails, 0, "trains without rails");
		h.assertValueEqual(trains.size(), 1, "trains on the rails");
		h.assertTrue(Math.abs(trains.getFirst().getX() - middle.x()) < 0.01, "the train is not on the rail");
		h.succeed();
	}

	@GameTest(maxTicks = 200)
	public void debugVehiclesGivesEachVehicleOnce(GameTestHelper h) {
		ServerPlayer player = player(h);
		whenActive(h, Stream.of(-16, 0, 16).map(across -> player.blockPosition().offset(across, 0, 14)).toList(),
			() -> assertLine(h, player));
	}

	private static void whenActive(GameTestHelper h, List<BlockPos> places, Runnable check) {
		places.forEach(pos -> ForcedChunks.force(h.getLevel(), pos.getX() >> 4, pos.getZ() >> 4));
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(places.stream().allMatch(h.getLevel()::isPositionEntityTicking),
				"the chunks are not active"))
			.thenExecute(check)
			.thenSucceed();
	}

	private static List<BlockPos> inFrontOf(ServerPlayer player) {
		return List.of(player.blockPosition(), player.blockPosition().south(16));
	}

	private static void assertLine(GameTestHelper h, ServerPlayer player) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		List<Craft> before = List.copyOf(civ.state().military.crafts);
		run(h, player, "civ debug vehicles");
		List<Craft> made = civ.state().military.crafts.stream().filter(craft -> !before.contains(craft)).toList();
		List<Craft> line = made.stream().filter(craft -> craft.homeShipId == null).toList();
		boolean hasBodies = line.stream().anyMatch(craft -> civ.craftBodies().body(craft.id).isPresent());
		civ.state().military.crafts.removeAll(made);
		civ.craftBodies().update(civ, h.getLevel());
		player.discard();
		List<String> vehicles = CivilizationsMod.MILITARY.catalog().units().stream().filter(UnitType::isCraft)
			.map(UnitType::id).sorted().toList();
		h.assertValueEqual(line.stream().map(craft -> craft.typeId).sorted().toList(), vehicles, "vehicles in the line");
		h.assertTrue(line.stream().allMatch(Craft::isForEverybody), "a vehicle has an owner");
		h.assertValueEqual(made.size() - line.size(), AIRCRAFT_ON_THE_CARRIERS, "aircraft on the two carriers");
		h.assertTrue(hasBodies, "no vehicle is in the world");
	}

	@GameTest(maxTicks = 200)
	public void debugEverythingGivesAJetWithoutAKingdom(GameTestHelper h) {
		ServerPlayer player = player(h);
		whenActive(h, inFrontOf(player), () -> assertJetWithoutAKingdom(h, player));
	}

	private static void assertJetWithoutAKingdom(GameTestHelper h, ServerPlayer player) {
		run(h, player, "civ debug everything");
		run(h, player, BUILD_JET);
		long jets = jetsNear(h, player);
		run(h, player, "civ debug everything");
		removeJets(h, player);
		h.assertValueEqual(jets, 1L, "jets without a kingdom");
	}

	@GameTest(maxTicks = 200)
	public void debugEverythingGivesAJetTheRulerMayFly(GameTestHelper h) {
		ServerPlayer player = player(h);
		whenActive(h, inFrontOf(player), () -> assertRulerBoardsTheJet(h, player));
	}

	private static void assertRulerBoardsTheJet(GameTestHelper h, ServerPlayer player) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		Village village = new Village(VILLAGE, "Debug", Positions.toPos(h.absolutePos(new BlockPos(1, 1, 1))), 1L);
		var kingdom = TestKingdoms.ruled(civ.state(), village, new PlayerRef(player.getUUID()));
		run(h, player, "civ debug everything");
		run(h, player, BUILD_JET);
		var crafts = civ.state().military.crafts.stream().filter(craft -> craft.kingdomId == kingdom.id).toList();
		boolean boards = crafts.stream().map((Craft craft) -> civ.craftBodies().body(craft.id))
			.flatMap(java.util.Optional::stream)
			.anyMatch(body -> player.startRiding(body, true, true));
		run(h, player, "civ debug everything");
		player.stopRiding();
		civ.state().military.crafts.removeAll(crafts);
		civ.craftBodies().update(civ, h.getLevel());
		TestKingdoms.remove(civ.state(), village);
		h.assertValueEqual(crafts.size(), 1, "craft records");
		h.assertTrue(boards, "the ruler can sit in the jet");
	}
}
