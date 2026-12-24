package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public final class HandoverGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final int FIRST_ID = 8831;
	private static final int FIGHT_TICKS = 1200;
	private static final int WALL_FROM = -1;
	private static final int WALL_TO = 18;
	private static final int WALL_HEIGHT = 3;

	private static final class Fight {
		private final BattleField field;
		private final Army first;
		private final Army second;
		private final Battle battle;

		private Fight(GameTestHelper context, int number, String unit, int count) {
			field = new BattleField(context, FIRST_ID + 2 * number);
			field.war();
			first = field.own(unit, count, 2, 2);
			second = field.foe(unit, count, 2, 14);
			battle = field.battle(first, second);
		}

		private void near() {
			Handover.toNear(field.level().getServer(), battle);
		}

		private void far() {
			Handover.toFar(field.level().getServer(), battle);
		}

		private void farSteps(int steps) {
			List<Battle> battles = field.state().military.battles;
			List<Battle> others = battles.stream().filter(other -> other != battle).toList();
			battles.removeAll(others);
			Battles.advance(field.state(), CivServer.battleRules(), battle.doneStep + steps);
			battles.addAll(others);
		}

		private int known() {
			Set<SoldierId> all = new HashSet<>(battle.dead);
			all.addAll(battle.missing);
			BattleField.soldiers(first).forEach(soldier -> all.add(soldier.id));
			BattleField.soldiers(second).forEach(soldier -> all.add(soldier.id));
			return all.size();
		}

		private boolean isOver() {
			return !field.state().military.battles.contains(battle);
		}
	}

	private static void scene(GameTestHelper context, int number, String unit, int count, Consumer<Fight> test) {
		Scenes.ready(context).thenExecute(() -> test.accept(new Fight(context, number, unit, count))).thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void farNearFarWithNoTimeChangesNothing(GameTestHelper context) {
		scene(context, 0, BattleField.ARCHER, 6, fight -> {
			BattleField.soldier(fight.first, 0).healthPart = 0.35;
			BattleField.soldier(fight.first, 1).lastDamage = 2.3;
			Army first = fight.first.copy();
			Army second = fight.second.copy();
			Battle battle = fight.battle.copy();
			fight.near();
			context.assertTrue(fight.field.hasBody(BattleField.soldier(fight.first, 0)), "the soldiers have bodies");
			fight.far();
			context.assertFalse(fight.field.hasBody(BattleField.soldier(fight.first, 0)), "the bodies are gone");
			context.assertValueEqual(fight.first, first, "first army");
			context.assertValueEqual(fight.second, second, "second army");
			context.assertValueEqual(fight.battle, battle, "battle");
		});
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 400)
	public void tenChangesInTenSecondsHealNobody(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		Map<SoldierId, Double> health = new HashMap<>();
		Consumer<Boolean> change = near -> {
			for (Army army : new Army[] {fight[0].first, fight[0].second}) {
				for (Soldier soldier : BattleField.soldiers(army)) {
					context.assertTrue(soldier.healthPart <= health.getOrDefault(soldier.id, 1.0), "nobody heals");
					health.put(soldier.id, soldier.healthPart);
				}
			}
			if (!fight[0].isOver()) {
				context.assertValueEqual(fight[0].known(), 24, "soldiers");
				if (near) {
					fight[0].near();
				} else {
					fight[0].far();
				}
			}
		};
		var sequence = Scenes.ready(context).thenExecute(() -> fight[0] = new Fight(context, 1, BattleField.SWORDSMAN, 12));
		for (int i = 0; i < 10; i++) {
			boolean near = i % 2 == 0;
			sequence = sequence.thenExecuteAfter(20, () -> change.accept(near));
		}
		sequence.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 1500)
	public void sumOfSoldiersIsConstantUntilOneSideIsBeaten(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		int[] ticks = {0};
		Scenes.ready(context)
			.thenExecute(() -> {
				fight[0] = new Fight(context, 2, BattleField.SWORDSMAN, 12);
				fight[0].near();
			})
			.thenWaitUntil(() -> {
				context.assertValueEqual(fight[0].known(), 24, "soldiers");
				ticks[0]++;
				context.assertTrue(fight[0].isOver() || ticks[0] > FIGHT_TICKS, "the battle is over");
			})
			.thenExecute(() -> {
				context.assertTrue(fight[0].isOver(), "one side is beaten in " + FIGHT_TICKS + " ticks: "
					+ fight[0].field.describe(fight[0].first) + " | " + fight[0].field.describe(fight[0].second));
				context.assertFalse(fight[0].battle.dead.isEmpty(), "soldiers died: "
					+ fight[0].field.describe(fight[0].first) + " | " + fight[0].field.describe(fight[0].second));
			})
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 1500)
	public void aWallBehindAnArmyDoesNotEndTheBattle(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		int[] ticks = {0};
		Scenes.ready(context)
			.thenExecute(() -> {
				for (int i = WALL_FROM; i <= WALL_TO; i++) {
					for (int y = 1; y <= WALL_HEIGHT; y++) {
						context.setBlock(new BlockPos(i, y, WALL_FROM), Blocks.STONE);
						context.setBlock(new BlockPos(i, y, WALL_TO), Blocks.STONE);
						context.setBlock(new BlockPos(WALL_FROM, y, i), Blocks.STONE);
						context.setBlock(new BlockPos(WALL_TO, y, i), Blocks.STONE);
					}
				}
				fight[0] = new Fight(context, 7, BattleField.SWORDSMAN, 12);
				fight[0].near();
			})
			.thenWaitUntil(() -> {
				ticks[0]++;
				context.assertTrue(fight[0].isOver() || ticks[0] > FIGHT_TICKS, "the battle is over");
			})
			.thenExecute(() -> {
				String state = fight[0].field.describe(fight[0].first) + " | " + fight[0].field.describe(fight[0].second);
				context.assertTrue(fight[0].isOver(), "one side is beaten: " + state);
				context.assertFalse(fight[0].battle.dead.isEmpty(), "soldiers died: " + state);
			})
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void trappedSoldierStaysAtItsPlace(GameTestHelper context) {
		scene(context, 3, BattleField.SWORDSMAN, 6, fight -> {
			Soldier trapped = BattleField.soldier(fight.first, 0);
			trapped.state = SoldierState.TRAPPED;
			Vec3d place = trapped.position;
			fight.farSteps(3);
			fight.near();
			context.assertValueEqual(trapped.position, place, "place of the trapped soldier");
			context.assertFalse(BattleField.soldier(fight.first, 1).position.equals(place), "the others are in a line");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void timeJumpDoesNotTouchANearBattle(GameTestHelper context) {
		scene(context, 4, BattleField.SWORDSMAN, 6, fight -> {
			fight.near();
			Army first = fight.first.copy();
			fight.farSteps(1000);
			context.assertValueEqual(fight.first, first, "first army");
			context.assertTrue(fight.battle.dead.isEmpty(), "nobody died in the jump");
			context.assertFalse(fight.isOver(), "the battle goes on");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void serverRestartContinuesTheBattle(GameTestHelper context) {
		scene(context, 5, BattleField.SWORDSMAN, 6, fight -> {
			fight.battle.near = true;
			CivServer civ = fight.field.civ();
			context.assertFalse(fight.field.hasBody(BattleField.soldier(fight.first, 0)), "no body after the start");
			civ.nearBattles().tick(fight.field.level().getServer(), civ);
			context.assertTrue(fight.battle.near, "the battle is still near");
			context.assertTrue(fight.field.hasBody(BattleField.soldier(fight.first, 0)), "the soldiers have bodies again");
		});
	}

	@GameTest(environment = ENVIRONMENT)
	public void battleWithoutAnActiveCentreBecomesFar(GameTestHelper context) {
		scene(context, 6, BattleField.SWORDSMAN, 6, fight -> {
			Battle away = new Battle(fight.field.state().military.newId(), fight.battle.sides.get(0),
				fight.battle.sides.get(1), fight.battle.place.add(new Vec3d(40000, 0, 0)), 0, 1);
			away.near = true;
			fight.field.state().military.battles.remove(fight.battle);
			fight.field.state().military.battles.add(away);
			CivServer civ = fight.field.civ();
			civ.nearBattles().tick(fight.field.level().getServer(), civ);
			context.assertFalse(away.near, "the battle is far");
		});
	}
}
