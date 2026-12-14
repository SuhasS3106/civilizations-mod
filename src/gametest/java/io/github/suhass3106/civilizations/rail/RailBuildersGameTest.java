package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.citizen.CitizenBodies;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RailBuildersGameTest {
	private static final int VILLAGE_ID = 9511;

	@GameTest(environment = "civilizations:rail_camp", setupTicks = 0)
	public void railBuilderSpawnsAtTheCampAndComesHomeWhenReleased(GameTestHelper h) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		BlockPos base = h.absolutePos(BlockPos.ZERO);
		Village village = new Village(VILLAGE_ID, "Camp", new Pos(base.getX(), base.getY(), base.getZ()), 1L);
		village.status = Village.Status.RULED;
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
