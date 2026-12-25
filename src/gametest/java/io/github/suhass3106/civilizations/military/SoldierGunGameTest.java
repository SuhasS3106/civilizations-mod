package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.military.body.GrenadeProjectile;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;

public final class SoldierGunGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final String MUSKETEER = "civilizations:musketeer";
	private static final String DRAGOON = "civilizations:dragoon";
	private static final String GRENADIER = "civilizations:grenadier";
	private static final int FIRST_ID = 8851;
	private static final int SHOTS = 16;

	private record Fight(BattleField field, Army own, Army foe) {
		static Fight start(GameTestHelper context, int id, String unit, int count, int distance) {
			BattleField field = new BattleField(context, id);
			field.war();
			Army own = field.own(unit, count, 3, 2);
			Army foe = field.foe(BattleField.SWORDSMAN, 3, 3, 2 + distance);
			Handover.toNear(field.level().getServer(), field.battle(own, foe));
			return new Fight(field, own, foe);
		}

		boolean hasAWound() {
			return BattleField.soldiers(foe).stream()
				.anyMatch(soldier -> soldier.healthPart < 1 || soldier.state != SoldierState.READY);
		}
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 300)
	public void musketeerFiresAndReloadsBetweenShots(GameTestHelper context) {
		AtomicReference<Fight> fight = new AtomicReference<>();
		long[] firstShot = new long[1];
		Scenes.ready(context)
			.thenExecute(() -> fight.set(Fight.start(context, FIRST_ID, MUSKETEER, 1, 14)))
			.thenWaitUntil(() -> {
				Soldier soldier = BattleField.soldier(fight.get().own(), 0);
				context.assertTrue(soldier.ammunition < SHOTS, "no shot: " + fight.get().field().describe(fight.get().own()));
				firstShot[0] = context.getTick();
			})
			.thenExecuteAfter(20, () -> context.assertValueEqual(
				BattleField.soldier(fight.get().own(), 0).ammunition, SHOTS - 1, "rounds one second after the shot"))
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 600)
	public void emptyMusketeerUsesTheBayonet(GameTestHelper context) {
		AtomicReference<Fight> fight = new AtomicReference<>();
		Scenes.ready(context).thenExecute(() -> {
			fight.set(Fight.start(context, FIRST_ID + 2, MUSKETEER, 3, 8));
			BattleField.soldiers(fight.get().own()).forEach(soldier -> soldier.ammunition = 0);
		}).thenWaitUntil(() -> context.assertTrue(fight.get().hasAWound(),
			"no bayonet hit: " + fight.get().field().describe(fight.get().own()))).thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 400)
	public void dragoonLeavesTheHorseToFire(GameTestHelper context) {
		AtomicReference<Fight> fight = new AtomicReference<>();
		Scenes.ready(context)
			.thenExecute(() -> fight.set(Fight.start(context, FIRST_ID + 4, DRAGOON, 1, 14)))
			.thenWaitUntil(() -> {
				Soldier dragoon = BattleField.soldier(fight.get().own(), 0);
				context.assertTrue(dragoon.ammunition < SHOTS,
					"no shot: " + fight.get().field().describe(fight.get().own()));
				SoldierBody body = fight.get().field().body(dragoon);
				context.assertFalse(body.isPassenger(), "the dragoon fires from the horse");
			}).thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 100)
	public void grenadeKeepsTheBlockLimits(GameTestHelper context) {
		Scenes.ready(context).thenExecute(() -> {
			BattleField field = new BattleField(context, FIRST_ID + 6);
			Soldier soldier = BattleField.soldier(field.own(GRENADIER, 1, 4, 4), 0);
			field.updateBodies();
			SoldierBody body = field.body(soldier);
			Blast blast = CivilizationsMod.MILITARY.catalog().weapon("civilizations:grenade").orElseThrow().blast()
				.orElseThrow();
			context.assertTrue(blast.maxBlocks() <= 12 && blast.blockRadius() <= 2, "the limits of the grenade");
			GrenadeProjectile.launch(field.level(), body, body.position().add(0, 0, 8), blast);
			AABB near = body.getBoundingBox().inflate(4);
			context.assertTrue(!field.level().getEntitiesOfClass(GrenadeProjectile.class, near).isEmpty(), "no grenade");
		}).thenSucceed();
	}
}
