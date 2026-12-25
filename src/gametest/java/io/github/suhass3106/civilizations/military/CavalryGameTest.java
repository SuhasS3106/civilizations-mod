package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.military.body.SoldierHorse;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public final class CavalryGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final String KNIGHT = "civilizations:knight";
	private static final int FIRST_ID = 8951;

	private static SoldierHorse horse(BattleField field, Soldier soldier) {
		if (field.body(soldier).getVehicle() instanceof SoldierHorse horse) {
			return horse;
		}
		throw field.context.assertionException("the knight has no horse");
	}

	@GameTest(environment = ENVIRONMENT)
	public void knightStartsOnAHorseWithTheRecordedHealth(GameTestHelper context) {
		Scenes.ready(context).thenExecute(() -> {
			BattleField field = new BattleField(context, FIRST_ID);
			Soldier soldier = BattleField.soldier(field.own(KNIGHT, 1, 8, 8), 0);
			soldier.horseHealthPart = 0.5;
			field.updateBodies();
			SoldierHorse horse = horse(field, soldier);
			context.assertValueEqual(horse.getHealth(), 12.0F, "health of the horse");
			field.civ().soldierBodies().remove(List.of(soldier.id));
			context.assertTrue(horse.isRemoved(), "the horse goes with its rider");
			context.assertValueEqual(soldier.horseHealthPart, 0.5, "record of the horse");
		}).thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 100)
	public void riderFightsOnFootWhenTheHorseDies(GameTestHelper context) {
		AtomicReference<BattleField> field = new AtomicReference<>();
		AtomicReference<Soldier> soldier = new AtomicReference<>();
		Scenes.ready(context).thenExecute(() -> {
			field.set(new BattleField(context, FIRST_ID + 2));
			soldier.set(BattleField.soldier(field.get().own(KNIGHT, 1, 8, 8), 0));
			field.get().updateBodies();
			horse(field.get(), soldier.get()).hurtServer(field.get().level(),
				field.get().level().damageSources().generic(), 1000);
		}).thenExecuteAfter(30, () -> {
			SoldierBody body = field.get().body(soldier.get());
			context.assertTrue(body.isAlive() && !body.isPassenger(), "the rider lives and stands");
			context.assertValueEqual(soldier.get().horseHealthPart, 0.0, "record of the horse");
			context.assertValueEqual(soldier.get().healthPart, 1.0, "record of the rider");
		}).thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 600)
	public void knightsRideToTheEnemyAndHit(GameTestHelper context) {
		AtomicReference<Army> riders = new AtomicReference<>();
		AtomicReference<Army> enemies = new AtomicReference<>();
		AtomicReference<Vec3d> start = new AtomicReference<>();
		Scenes.ready(context).thenExecute(() -> {
			BattleField field = new BattleField(context, FIRST_ID + 4);
			field.war();
			riders.set(field.own(KNIGHT, 3, 3, 3));
			enemies.set(field.foe(BattleField.SWORDSMAN, 3, 3, 14));
			Battle battle = field.battle(riders.get(), enemies.get());
			Handover.toNear(field.level().getServer(), battle);
			horse(field, BattleField.soldier(riders.get(), 0));
			start.set(BattleField.soldier(riders.get(), 0).position);
		}).thenWaitUntil(() -> {
			context.assertTrue(enemies.get().squads.stream().flatMap(squad -> squad.members.stream())
				.anyMatch(soldier -> soldier.healthPart < 1 || soldier.horseHealthPart < 1), "an enemy has a wound");
			context.assertTrue(BattleField.soldier(riders.get(), 0).position.subtract(start.get()).horizontalLength() > 2,
				"the first knight moved");
		}).thenSucceed();
	}
}
