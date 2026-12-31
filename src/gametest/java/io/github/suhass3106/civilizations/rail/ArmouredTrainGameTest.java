package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftCollision;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class ArmouredTrainGameTest {
	private static final int TOWN_TRAIN = 5_000_001;
	private static final int CHUNK_X = (TrainLine.FAR_X >> 4) + 300;
	private static final double EAST = -90;
	private static final double WEST = 90;
	private static final double HALF_LENGTH = 9;

	private static Craft give(GameTestHelper h, CraftMotion place) {
		CivServer civ = TrainLine.civ(h);
		UnitType type = CivilizationsMod.MILITARY.catalog().unit("civilizations:armoured_train").orElseThrow();
		Craft craft = DebugCraft.give(civ.state(), type, Optional.empty(), place);
		TestCleanup.onFinish(h, () -> {
			civ.state().military.crafts.remove(craft);
			civ.state().military.records.wrecks.removeIf(wreck -> wreck.id() == craft.id);
			civ.craftBodies().update(civ, h.getLevel());
		});
		return craft;
	}

	private static void waitForChunk(GameTestHelper h, Vec3d place) {
		h.assertTrue(h.getLevel().isPositionEntityTicking(BlockPos.containing(place.x(), place.y(), place.z())),
			"the chunk is not active");
	}

	@GameTest(maxTicks = 1_200)
	public void theComputerWaitsAtARedSignal(GameTestHelper h) {
		CivServer civ = TrainLine.civ(h);
		RailNetwork network = civ.state().rail;
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		int chunkZ = base.getZ() >> 4;
		Vec3d start = new Vec3d(CHUNK_X << 4, base.getY() + 2, (chunkZ << 4) + 8.5);
		RailEdge line = new RailEdge(network.newId(), EdgeKind.MAIN, -1, -1,
			List.of(CubicBezier3D.line(start, start.add(new Vec3d(300, 0, 0)))));
		line.status = EdgeStatus.ACTIVE;
		line.builtDistance = line.length();
		network.edges.add(line);
		TestCleanup.onFinish(h, () -> {
			network.releaseAll(TOWN_TRAIN);
			network.edges.remove(line);
		});
		for (int x = 5; x <= 14; x++) {
			ForcedChunks.force(h.getLevel(), CHUNK_X + x, chunkZ);
		}
		Section held = Section.of(line).get(1);
		network.sectionHolder.put(held, TOWN_TRAIN);
		double border = start.x() + held.start(line);
		Vec3d from = start.add(new Vec3d(100, 0, 0));
		Vec3d goal = start.add(new Vec3d(200, 0, 0));
		Craft craft = give(h, CraftMotion.at(from, EAST));
		h.onEachTick(() -> craft.crew.put(Crew.DRIVER, new SoldierId(-1, -1)));
		h.startSequence()
			.thenWaitUntil(() -> {
				waitForChunk(h, from);
				waitForChunk(h, goal);
				h.assertTrue(civ.craftBodies().body(craft.id).isPresent(), "there is no body");
			})
			.thenExecute(() -> craft.motion = CraftMotion.at(goal, EAST))
			.thenIdle(200)
			.thenExecute(() -> {
				double nose = nose(h, craft);
				h.assertTrue(nose > from.x() + HALF_LENGTH + 5, "it does not start: " + nose);
				h.assertTrue(nose <= border, "it goes past the red signal at " + border + ": " + nose);
				network.releaseAll(TOWN_TRAIN);
			})
			.thenWaitUntil(() -> h.assertTrue(nose(h, craft) > border + 20, "it does not continue"))
			.thenSucceed();
	}

	private static double nose(GameTestHelper h, Craft craft) {
		CivServer civ = TrainLine.civ(h);
		Optional<CraftBody> body = civ.craftBodies().body(craft.id);
		h.assertTrue(body.isPresent(), "the body is gone, known: " + civ.state().military.crafts.contains(craft)
			+ ", at " + craft.motion + ", stowed: " + craft.stowed);
		return body.orElseThrow().motion().position().x() + HALF_LENGTH;
	}

	@GameTest(maxTicks = 400)
	public void aPlayerWhoHitsATownTrainDamagesBoth(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 400, List.of(CarKind.LOCOMOTIVE), true);
		CivServer civ = TrainLine.civ(h);
		line.train.food = 100;
		for (int x = 1; x <= 4; x++) {
			ForcedChunks.force(h.getLevel(), line.chunkX + x, line.chunkZ);
		}
		h.startSequence()
			.thenWaitUntil(() -> {
				h.assertFalse(line.entities().isEmpty(), "there is no town train");
				waitForChunk(h, new Vec3d(line.entities().getFirst().getX() + 40, line.y, line.z));
			})
			.thenExecute(() -> {
				double front = line.entities().getFirst().getX() + CarKind.LOCOMOTIVE.length() / 2;
				Craft craft = give(h, CraftMotion.at(new Vec3d(front + HALF_LENGTH + 9, line.y, line.z), WEST));
				civ.craftBodies().update(civ, h.getLevel());
				CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
				ServerPlayer driver = MockPlayers.make(h);
				TestCleanup.onFinish(h, () -> MockPlayers.leave(h.getLevel().getServer(), driver));
				body.interact(driver, InteractionHand.MAIN_HAND, Vec3.ZERO);
				h.assertTrue(body.driver().isPresent(), "there is no driver");
				for (int step = 0; step < 40 && !body.isRemoved(); step++) {
					CraftMotion now = body.motion();
					CraftMotion next = new CraftMotion(now.position().add(new Vec3d(-0.6, 0, 0)), WEST, 0, 0, 0.6);
					body.moveTo(CraftCollision.apart(body, now, next));
					body.tick();
				}
				double nose = body.motion().position().x() - HALF_LENGTH;
				double health = CraftParts.health(craft, CraftParts.BODY);
				h.assertTrue(nose > front - 1.5, "it goes through the town train: " + nose + " and " + front);
				h.assertTrue(health > 0 && health < 1, "the armoured train has " + health);
				h.assertTrue(line.train.food < 100, "the town train lost nothing");
			})
			.thenSucceed();
	}
}
