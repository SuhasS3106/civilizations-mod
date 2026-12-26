package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.GunSide;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

public final class WarshipGameTest {
	private static final String WARSHIP = "civilizations:sailing_warship";
	private static final int FAR = 5000;
	private static final int ENEMY = 13;
	private static final int AMMUNITION = 60;

	private record Fight(CivServer civ, Craft ship, Craft enemy) {
	}

	private static Fight fight(GameTestHelper h, int villageId, double yaw) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		BlockPos base = h.absolutePos(new BlockPos(4, 1, 1));
		Village home = new Village(villageId, "Sailors " + villageId, Positions.toPos(base.offset(0, 0, FAR)), 1L);
		Village other = new Village(villageId + 1, "Wagons " + villageId, Positions.toPos(base.offset(0, 0, 2 * FAR)), 1L);
		Kingdom own = TestKingdoms.npc(state, home);
		Kingdom foe = TestKingdoms.npc(state, other);
		Craft ship = craft(h, state, WARSHIP, own, 0, yaw);
		Craft enemy = craft(h, state, "civilizations:supply_wagon", foe, ENEMY, 0);
		Wars.declare(state, own, foe, "test", 0);
		civ.craftBodies().update(civ, h.getLevel());
		TestCleanup.onFinish(h, () -> {
			state.military.crafts.removeAll(List.of(ship, enemy));
			civ.craftBodies().update(civ, h.getLevel());
			Wars.between(state, own.id, foe.id).ifPresent(war -> Wars.end(state, war.id));
			TestKingdoms.remove(state, home);
			TestKingdoms.remove(state, other);
		});
		return new Fight(civ, ship, enemy);
	}

	private static Craft craft(GameTestHelper h, CivWorldState state, String unit, Kingdom owner, int distance, double yaw) {
		Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 1.5 + distance));
		Craft made = new Craft(state.military.newId(), unit, unit, owner.id,
			CraftMotion.at(new Vec3d(at.x, at.y, at.z), yaw));
		man(made, owner.capitalId);
		made.heavyAmmunition = AMMUNITION;
		state.military.crafts.add(made);
		return made;
	}

	private static void man(Craft craft, int villageId) {
		List<String> seats = CivilizationsMod.MILITARY.catalog().unit(craft.typeId).orElseThrow().crew().seats();
		for (int i = 0; i < seats.size(); i++) {
			craft.crew.put(seats.get(i), new SoldierId(villageId, i + 1));
		}
	}

	@GameTest(maxTicks = 300)
	public void warshipFiresFromItsSide(GameTestHelper h) {
		Fight[] fight = new Fight[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> fight[0] = fight(h, 9981, 90))
			.thenWaitUntil(() -> {
				man(fight[0].ship(), 9981);
				CraftGuns guns = fight[0].civ().craftBodies().guns();
				long now = h.getLevel().getGameTime();
				h.assertTrue(fight[0].ship().heavyAmmunition < AMMUNITION, "no broadside");
				h.assertTrue(guns.isSideLoaded(fight[0].ship(), GunSide.RIGHT, now)
					!= guns.isSideLoaded(fight[0].ship(), GunSide.LEFT, now), "both sides fired");
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void ballHurtsTheShipThatItHits(GameTestHelper h) {
		Fight[] fight = new Fight[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> {
				fight[0] = fight(h, 9985, 90);
				CraftBodies bodies = fight[0].civ().craftBodies();
				CraftBody target = bodies.body(fight[0].ship().id).orElseThrow();
				CraftBody enemy = bodies.body(fight[0].enemy().id).orElseThrow();
				WeaponType gun = CivilizationsMod.MILITARY.catalog().weapon("civilizations:ship_cannon").orElseThrow();
				Vec3 bow = target.position().add(target.length() * 0.35, 2, 0);
				BallProjectile.launch(h.getLevel(), bow.add(0, 0, 9), bow, gun, enemy);
			})
			.thenIdle(20)
			.thenExecute(() -> {
				double left = Math.min(CraftParts.health(fight[0].ship(), CraftParts.BODY),
					CraftParts.health(fight[0].ship(), CraftParts.WEAPON));
				h.assertTrue(left < 0.95, "the ball does no damage, left " + left);
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void warshipDoesNotFireOverItsBow(GameTestHelper h) {
		Fight[] fight = new Fight[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> fight[0] = fight(h, 9983, 0))
			.thenExecuteFor(60, () -> man(fight[0].ship(), 9983))
			.thenExecute(() -> h.assertTrue(fight[0].ship().heavyAmmunition == AMMUNITION, "the ship fired over its bow"))
			.thenSucceed();
	}
}
