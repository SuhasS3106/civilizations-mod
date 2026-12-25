package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.siege.Minefield;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class VehicleGameTest {
	private static final String TANK = "civilizations:tank";
	private static final int HOME = 14011;
	private static final int MINED_HOME = 14012;
	private static final int MINER_HOME = 14013;
	private static final int FAR = 5000;
	private static final int WALL = 8;
	private static final int WALL_END = 8;
	private static final int BEHIND = 17;

	private static final class Drive {
		private final CivServer civ;
		private final Craft tank;
		private final Vec3 wall;
		private final GameTestHelper h;
		private final Soldier driver;
		private boolean touchedTheWall;

		private Drive(GameTestHelper h, int homeId) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			CivWorldState state = civ.state();
			Vec3d start = place(h, 1.5);
			wall = h.absoluteVec(new Vec3(0, 1, WALL));
			for (int x = 0; x <= WALL_END; x++) {
				for (int y = 1; y <= 4; y++) {
					h.setBlock(new BlockPos(x, y, WALL), Blocks.STONE_BRICKS);
				}
			}
			Village home = new Village(homeId, "Drivers", Positions.toPos(h.absolutePos(BlockPos.ZERO).offset(0, 0, FAR)), 1L);
			Kingdom own = TestKingdoms.npc(state, home);
			Citizen citizen = new Citizen(home.newId(), "Driver", false, false);
			home.citizens.add(citizen);
			Army army = Armies.create(state, own.id, "Tanks");
			Squad squad = Armies.addSquad(state, army, TANK, place(h, BEHIND));
			driver = Armies.enlist(state, squad.id, new SoldierId(homeId, citizen.id), TANK).orElseThrow();
			driver.position = place(h, BEHIND);
			tank = new Craft(state.military.newId(), TANK, TANK, own.id, CraftMotion.at(start, 0));
			tank.crew.put("driver", driver.id);
			squad.crafts.add(tank.id);
			state.military.crafts.add(tank);
			civ.craftBodies().update(civ, h.getLevel());
			tank.motion = CraftMotion.at(place(h, BEHIND), 0);
			TestCleanup.onFinish(h, () -> {
				state.military.crafts.remove(tank);
				state.military.armies.remove(army);
				civ.craftBodies().update(civ, h.getLevel());
				TestKingdoms.remove(state, home);
			});
		}

		private static Vec3d place(GameTestHelper h, double z) {
			Vec3 at = h.absoluteVec(new Vec3(4.5, 1, z));
			return new Vec3d(at.x, at.y, at.z);
		}

		private Vec3 body() {
			return civ.craftBodies().body(tank.id).map(CraftBody::position).orElseThrow(() -> h.assertionException(
				"no body, motion " + tank.motion + " crew " + tank.crew + " driver " + driver.position + " stowed "
					+ tank.stowed + " known " + civ.state().military.crafts.contains(tank)));
		}

		private void watch() {
			Vec3 now = body();
			touchedTheWall |= now.z >= wall.z && now.z < wall.z + 1 && now.x >= wall.x && now.x < wall.x + WALL_END + 1;
		}
	}

	@GameTest(maxTicks = 1200)
	public void mineStopsAnEnemyTank(GameTestHelper h) {
		List<Drive> drive = new java.util.ArrayList<>();
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> {
				Drive now = new Drive(h, MINED_HOME);
				drive.add(now);
				CivWorldState state = now.civ.state();
				Village town = new Village(MINER_HOME, "Miners",
					Positions.toPos(h.absolutePos(BlockPos.ZERO).offset(0, 0, FAR + FAR)), 1L);
				Kingdom miners = TestKingdoms.npc(state, town);
				War war = Wars.declare(state, miners, Kingdoms.of(state, MINED_HOME).orElseThrow(), "test", 0);
				state.military.records.minefields.add(new Minefield(state.military.newId(), miners.id,
					"civilizations:land_mine", now.tank.motion.position(), 40, 100_000));
				TestCleanup.onFinish(h, () -> {
					Wars.end(state, war.id);
					TestKingdoms.remove(state, town);
				});
			})
			.thenWaitUntil(() -> h.assertTrue(!CraftParts.canMove(drive.getFirst().tank), "the tank still moves"))
			.thenSucceed();
	}

	@GameTest(maxTicks = 1200)
	public void tankDrivesRoundAWall(GameTestHelper h) {
		List<Drive> drive = new java.util.ArrayList<>();
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> drive.add(new Drive(h, HOME)))
			.thenWaitUntil(() -> {
				Drive now = drive.getFirst();
				now.watch();
				h.assertTrue(now.body().z > now.wall.z + 5, "the tank is at " + now.body() + ", the wall at " + now.wall
					+ ", crew " + now.tank.crew + ", goal " + now.tank.motion.position() + ", squads "
					+ Armies.squadOf(now.civ.state(), now.driver.id));
			})
			.thenExecute(() -> h.assertTrue(!drive.getFirst().touchedTheWall, "the tank went through the wall"))
			.thenSucceed();
	}
}
