package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.citizen.CitizenBodies;
import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.goal.BuildTaskGoal;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class RailBuildersGameTest {
	private static final int VILLAGE_ID = 9511;
	private static final int WORKING_VILLAGE_ID = 9512;
	private static final int EDGE_ID = 951200;
	private static final int TWO_SWINGS = 200;

	@GameTest(environment = "civilizations:rail_camp", setupTicks = 0, maxTicks = 200)
	public void railBuilderTellsTheRailwayThatItReachedItsWork(GameTestHelper h) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		BlockPos feet = h.absolutePos(new BlockPos(3, 1, 3));
		h.getLevel().setBlock(feet.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		Village village = new Village(WORKING_VILLAGE_ID, "Works", new Pos(feet.getX(), feet.getY(), feet.getZ()), 1L);
		Citizen builder = new Citizen(village.newId(), "Builder", false, false);
		builder.job = Job.BUILDER;
		builder.railEdgeId = EDGE_ID;
		village.citizens.add(builder);
		civ.state().villages.add(village);
		CitizenEntity body = CivEntities.CITIZEN.create(h.getLevel(), EntitySpawnReason.EVENT);
		body.bind(village.id, builder.id);
		body.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		h.getLevel().addFreshEntity(body);
		TestCleanup.onFinish(h, () -> {
			body.discard();
			civ.railNearWork().remove(EDGE_ID);
			civ.state().villages.remove(village);
		});
		h.succeedWhen(() -> {
			h.assertTrue(body.onGround(), "the builder is not on the ground");
			NearWork work = new NearWork();
			work.assign(List.of(builder.id), 1, 0, index -> false);
			civ.railNearWork().put(EDGE_ID, work);
			body.assign(new WorkItem(WorkKind.PLACE, new Pos(feet.getX() + 2, feet.getY(), feet.getZ()),
				"minecraft:stone", 1));
			BuildTaskGoal goal = new BuildTaskGoal(body);
			goal.start();
			for (int i = 0; i < TWO_SWINGS; i++) {
				goal.tick();
			}
			h.assertTrue(work.claims().getFirst().reached(), "the railway does not know that the builder arrived");
		});
	}

	@GameTest(environment = "civilizations:rail_camp", setupTicks = 0)
	public void railBuilderSpawnsAtTheCampAndComesHomeWhenReleased(GameTestHelper h) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		Village village = new Village(VILLAGE_ID, "Camp", new Pos(base.getX(), base.getY(), base.getZ()), 1L);
		Citizen builder = new Citizen(village.newId(), "Builder", false, false);
		builder.job = Job.BUILDER;
		village.citizens.add(builder);
		RailEdge edge = new RailEdge(civ.state().rail.newId(), EdgeKind.MAIN, -1, -1, List.of(CubicBezier3D.line(
			new Vec3d(base.getX() + 500, base.getY() + 1, base.getZ()),
			new Vec3d(base.getX() + 900, base.getY() + 1, base.getZ()))));
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = 200;
		civ.state().villages.add(village);
		civ.state().rail.edges.add(edge);
		try {
			builder.railEdgeId = edge.id;
			BlockPos camp = CitizenBodies.spot(h.getLevel(), village, builder);
			h.assertTrue(Math.abs(camp.getX() - (base.getX() + 692)) <= 1, "the camp is not behind the frontier: " + camp);
			builder.railEdgeId = null;
			BlockPos home = CitizenBodies.spot(h.getLevel(), village, builder);
			h.assertTrue(Math.abs(home.getX() - base.getX()) < 32, "a released builder does not go home: " + home);
		} finally {
			civ.state().villages.remove(village);
			civ.state().rail.edges.remove(edge);
		}
		h.succeed();
	}
}
