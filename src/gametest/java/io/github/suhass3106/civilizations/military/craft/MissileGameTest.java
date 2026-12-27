package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MissileGameTest {
	private static final int FAR = 5000;
	private static final int WALL = 10;
	private static final int WALL_BLOCKS = 9 * 5;
	private static final int MOST_BLOCKS = 12;

	private static final class Site {
		final GameTestHelper h;
		final CivServer civ;
		final Kingdom own;
		final Kingdom foe;
		final Craft launcher;

		Site(GameTestHelper h, int villageId, boolean townIsHere) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			CivWorldState state = civ.state();
			BlockPos base = h.absolutePos(new BlockPos(4, 1, WALL));
			Village home = new Village(villageId, "Missiles " + villageId, Positions.toPos(base.offset(0, 0, FAR)), 1L);
			Village other = new Village(villageId + 1, "Walls " + villageId,
				Positions.toPos(townIsHere ? base : base.offset(0, 0, 2 * FAR)), 1L);
			own = TestKingdoms.npc(state, home);
			foe = TestKingdoms.npc(state, other);
			launcher = craft("civilizations:missile_crew", own, new Vec3(4.5, 1, 1.5));
			TestCleanup.onFinish(h, () -> {
				state.military.crafts.removeIf(craft -> craft.kingdomId == own.id || craft.kingdomId == foe.id);
				civ.craftBodies().update(civ, h.getLevel());
				Wars.between(state, own.id, foe.id).ifPresent(war -> Wars.end(state, war.id));
				TestKingdoms.remove(state, home);
				TestKingdoms.remove(state, other);
			});
		}

		Craft craft(String unit, Kingdom owner, Vec3 place) {
			Vec3 at = h.absoluteVec(place);
			Craft made = new Craft(civ.state().military.newId(), unit, unit, owner.id,
				CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
			civ.state().military.crafts.add(made);
			civ.craftBodies().update(civ, h.getLevel());
			return made;
		}

		void war() {
			Wars.declare(civ.state(), own, foe, "test", 0);
		}

		MissileProjectile launch(Vec3 to, Optional<Craft> target) {
			WeaponType weapon = CivilizationsMod.MILITARY.catalog().weapon("civilizations:guided_missile").orElseThrow();
			return MissileProjectile.launch(h.getLevel(), h.absoluteVec(new Vec3(4.5, 3, 4)), h.absoluteVec(to), weapon,
				civ.craftBodies().body(launcher.id).orElseThrow(), target);
		}

		void wall() {
			for (int x = 0; x <= 8; x++) {
				for (int y = 1; y <= 5; y++) {
					h.setBlock(new BlockPos(x, y, WALL), Blocks.DIRT);
				}
			}
		}

		long broken() {
			return WALL_BLOCKS - BlockPos.betweenClosedStream(new BlockPos(0, 1, WALL), new BlockPos(8, 5, WALL))
				.filter(pos -> h.getBlockState(pos).is(Blocks.DIRT)).count();
		}
	}

	@GameTest(environment = "civilizations:missiles", maxTicks = 300)
	public void missileAgainstAStructureNeedsAWar(GameTestHelper h) {
		Site[] site = new Site[1];
		MissileProjectile[] missile = new MissileProjectile[1];
		Vec3 middle = new Vec3(4.5, 3, WALL);
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h)).thenExecute(() -> {
			site[0] = new Site(h, 19951, true);
			site[0].wall();
			missile[0] = site[0].launch(middle, Optional.empty());
		}).thenWaitUntil(() -> h.assertTrue(missile[0].isRemoved(), "the missile still flies")).thenIdle(5)
			.thenExecute(() -> {
				h.assertValueEqual(site[0].broken(), 0L, "broken blocks of a neutral town");
				site[0].war();
				site[0].launch(middle, Optional.empty());
			}).thenWaitUntil(() -> h.assertTrue(site[0].broken() > 0, "the wall of the enemy is whole")).thenIdle(5)
			.thenExecute(() -> h.assertTrue(site[0].broken() <= MOST_BLOCKS, "broken blocks: " + site[0].broken()))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:missiles", maxTicks = 300)
	public void missileHitsTheCraftThatItFollows(GameTestHelper h) {
		Site[] site = new Site[1];
		Craft[] target = new Craft[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h)).thenExecute(() -> {
			site[0] = new Site(h, 19953, false);
			site[0].war();
			target[0] = site[0].craft("civilizations:supply_wagon", site[0].foe, new Vec3(4.5, 1, 14.5));
			site[0].launch(new Vec3(4.5, 5, 14.5), Optional.of(target[0]));
		}).thenWaitUntil(() -> h.assertTrue(!site[0].civ.state().military.crafts.contains(target[0])
			|| !target[0].partHealth.isEmpty(), "the wagon has no damage")).thenSucceed();
	}

	@GameTest(environment = "civilizations:missiles", maxTicks = 300)
	public void missileInTheAirIsCalculatedWhenTheAreaStops(GameTestHelper h) {
		Site[] site = new Site[1];
		Craft[] jet = new Craft[1];
		MissileProjectile[] missile = new MissileProjectile[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h)).thenExecute(() -> {
			site[0] = new Site(h, 19955, false);
			site[0].war();
			String type = "civilizations:fighter";
			Vec3 at = h.absoluteVec(new Vec3(4.5, 40, 50));
			Vec3d place = new Vec3d(at.x, at.y, at.z);
			jet[0] = new Craft(site[0].civ.state().military.newId(), type, type, site[0].foe.id,
				new CraftMotion(place, 0, 0, 0, 1.8));
			jet[0].mission = new Mission(Mission.Kind.STRIKE, 1, 0, place, Manoeuvre.CRUISE, 0, 0);
			missile[0] = site[0].launch(new Vec3(4.5, 40, 50), Optional.of(jet[0]));
			site[0].civ.state().military.crafts.add(jet[0]);
			h.assertTrue(missile[0].calculate(site[0].civ), "the calculated missile misses");
			h.assertFalse(site[0].civ.state().military.crafts.contains(jet[0]), "the jet flies on");
		}).thenWaitUntil(() -> h.assertTrue(missile[0].isRemoved(), "the missile flies without a target for ever"))
			.thenSucceed();
	}
}
