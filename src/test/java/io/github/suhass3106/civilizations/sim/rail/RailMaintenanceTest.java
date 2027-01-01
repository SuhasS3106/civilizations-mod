package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RailMaintenanceTest {
	@Test
	void enemySoldiersStopRepairsOnlyNearThem() {
		ArmyScene scene = new ArmyScene();
		var owner = scene.kingdom("West", 1);
		var enemy = scene.kingdom("East", 1);
		var soldier = scene.squad(enemy, 1).members.getFirst();
		soldier.position = ArmyScene.PLACE;
		RailEdge line = new RailEdge(1, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(ArmyScene.PLACE, new Vec3d(200, 64, 10))));
		line.ownerVillageId = owner.capitalId;
		line.status = EdgeStatus.ACTIVE;
		scene.state.rail.edges.add(line);
		var army = scene.state.military.armies.getFirst();
		RailMaintenance.sabotage(scene.state, army);
		assertTrue(line.gaps.isEmpty());
		Wars.declare(scene.state, enemy, owner, "land", 0);
		RailMaintenance.sabotage(scene.state, army);
		assertEquals(1, line.gaps.size());
		RailMaintenance.hit(scene.state, enemy.id, line.spline().sampleAt(100), 2);
		assertEquals(1, RailMaintenance.repairBrokenBeds(scene.state));
		assertEquals(1, line.gaps.size());
		soldier.position = line.spline().sampleAt(150);
		assertEquals(1, RailMaintenance.repairBrokenBeds(scene.state));
		assertTrue(line.gaps.isEmpty());
	}

	@Test
	void aConstructionObstacleNeedsARecheck() {
		CivWorldState state = new CivWorldState();
		RailEdge loaded = new RailEdge(1, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(10, 64, 10), new Vec3d(50, 64, 10))));
		loaded.status = EdgeStatus.BLOCKED;
		loaded.blockedAt = new Pos(20, 64, 10);

		RailEdge unloaded = new RailEdge(2, EdgeKind.MAIN, 2, 3,
			List.of(CubicBezier3D.line(new Vec3d(2000, 64, 10), new Vec3d(2050, 64, 10))));
		unloaded.status = EdgeStatus.BLOCKED;
		unloaded.blockedAt = new Pos(2020, 64, 10);

		state.rail.edges.add(loaded);
		state.rail.edges.add(unloaded);

		int repaired = RailMaintenance.repairBrokenBeds(state);

		assertEquals(0, repaired);
		assertEquals(EdgeStatus.BLOCKED, loaded.status);
		assertEquals(new Pos(20, 64, 10), loaded.blockedAt);
		assertEquals(EdgeStatus.BLOCKED, unloaded.status);
	}
}
