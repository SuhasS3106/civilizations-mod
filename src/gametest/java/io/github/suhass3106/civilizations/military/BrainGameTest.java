package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.brain.BrainLevel;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class BrainGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final int FIRST_ID = 8871;
	private static final int COUNT = 6;
	private static final double FARTHEST_FROM_POST = 16;

	private static final class Fight {
		private final BattleField field;
		private final Army first;
		private final Army second;
		private final Battle battle;

		private Fight(GameTestHelper context, int number, String unit, Optional<BrainLevel> level) {
			field = new BattleField(context, FIRST_ID + 2 * number);
			field.war();
			first = field.own(unit, COUNT, 2, 2);
			second = field.foe(unit, COUNT, 2, 14);
			battle = field.battle(first, second);
			use(level);
			TestCleanup.onFinish(context, () -> {
				field.state().military.brainsForTests.remove(field.kingdom.id);
				field.state().military.brainsForTests.remove(field.enemy.id);
			});
		}

		private void use(Optional<BrainLevel> level) {
			field.state().military.brainsForTests.put(field.kingdom.id, level);
			field.state().military.brainsForTests.put(field.enemy.id, level);
		}

		private void near() {
			Handover.toNear(field.level().getServer(), battle);
		}

		private List<Soldier> soldiers() {
			return Stream.of(first, second).flatMap(army -> BattleField.soldiers(army).stream()).filter(field::hasBody).toList();
		}

		private long choosing() {
			return soldiers().stream().map(field::body).filter(body -> body.driver().brainChoice().isPresent()).count();
		}
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 400)
	public void changeOfTheBrainWorksInARunningBattle(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				fight[0] = new Fight(context, 0, BattleField.ARCHER, Optional.empty());
				fight[0].near();
			})
			.thenExecuteAfter(40, () -> {
				context.assertValueEqual(fight[0].choosing(), 0L, "soldiers with a network before the change");
				fight[0].use(Optional.of(BrainLevel.MILITIA));
			})
			.thenExecuteAfter(30, () -> {
				context.assertTrue(fight[0].choosing() > 0, "networks choose after the change");
				fight[0].use(Optional.empty());
			})
			.thenExecuteAfter(30, () ->
				context.assertValueEqual(fight[0].choosing(), 0L, "soldiers with a network after the change back"))
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 500)
	public void networkSoldierObeysHold(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		Map<SoldierId, Vec3d> posts = new HashMap<>();
		Scenes.ready(context)
			.thenExecute(() -> {
				fight[0] = new Fight(context, 1, BattleField.SWORDSMAN, Optional.of(BrainLevel.MILITIA));
				for (Army army : List.of(fight[0].first, fight[0].second)) {
					army.squads.forEach(squad -> squad.order = Order.of(Order.HOLD,
						new OrderTarget.Place(squad.members.getFirst().position), Order.Giver.NOBODY, 0));
				}
				BattleField.soldiers(fight[0].first).forEach(soldier -> posts.put(soldier.id, soldier.position));
				fight[0].near();
			})
			.thenExecuteFor(200, () -> fight[0].soldiers().stream().filter(soldier -> posts.containsKey(soldier.id))
				.forEach(soldier -> {
					double away = soldier.position.subtract(posts.get(soldier.id)).horizontalLength();
					context.assertTrue(away <= FARTHEST_FROM_POST, "a soldier is " + away + " blocks from the post");
				}))
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 500)
	public void networkSoldierStaysOutOfLava(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				fill(context, -1, 6, 10, Blocks.STONE);
				fill(context, 0, 6, 10, Blocks.LAVA);
				fight[0] = new Fight(context, 2, BattleField.SWORDSMAN, Optional.of(BrainLevel.VETERAN));
				fight[0].near();
			})
			.thenExecuteFor(300, () -> fight[0].soldiers().stream().map(fight[0].field::body).forEach(body ->
				context.assertFalse(body.isInLava(), "a soldier is in the lava")))
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 400)
	public void reactionTimeFollowsTheLevel(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		long[] longest = {0, 0};
		Scenes.ready(context)
			.thenExecute(() -> {
				fight[0] = new Fight(context, 3, BattleField.ARCHER, Optional.of(BrainLevel.MILITIA));
				fight[0].near();
			})
			.thenExecuteFor(60, () -> longest[0] = Math.max(longest[0], longestWait(fight[0])))
			.thenExecute(() -> fight[0].use(Optional.of(BrainLevel.PROFESSIONAL)))
			.thenExecuteAfter(BrainLevel.MILITIA.decisionTicks() + 1, () -> { })
			.thenExecuteFor(60, () -> longest[1] = Math.max(longest[1], longestWait(fight[0])))
			.thenExecute(() -> {
				context.assertTrue(longest[0] > BrainLevel.PROFESSIONAL.decisionTicks(), "militia waits " + longest[0]);
				context.assertTrue(longest[0] <= BrainLevel.MILITIA.decisionTicks(), "militia waits " + longest[0]);
				context.assertTrue(longest[1] > 0, "professionals choose");
				context.assertTrue(longest[1] <= BrainLevel.PROFESSIONAL.decisionTicks(), "professionals wait " + longest[1]);
			})
			.thenSucceed();
	}

	private static long longestWait(Fight fight) {
		long now = fight.field.level().getGameTime();
		return fight.soldiers().stream().map(fight.field::body).map(SoldierBody::driver)
			.filter(driver -> driver.brainChoice().isPresent())
			.mapToLong(driver -> driver.nextBrainChoice() - now).max().orElse(0);
	}

	private static void fill(GameTestHelper context, int y, int fromZ, int toZ, Block block) {
		BlockPos from = context.absolutePos(new BlockPos(5, y, fromZ));
		BlockPos to = context.absolutePos(new BlockPos(8, y, toZ));
		BlockPos.betweenClosed(from, to).forEach(pos ->
			context.getLevel().setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL));
	}
}
