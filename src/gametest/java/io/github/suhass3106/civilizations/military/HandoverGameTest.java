package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.GuardGameTest;
import io.github.suhass3106.civilizations.military.battle.Handover;
import io.github.suhass3106.civilizations.military.battle.NearBattles;
import io.github.suhass3106.civilizations.military.bench.AttackLog;
import io.github.suhass3106.civilizations.military.body.SoldierArrow;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class HandoverGameTest {
	private static final int FAR_PLAYER = 2000;

	@GameTest(setupTicks = 0)
	public void farPlayerLoadsNoChunksForAReserve(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos place = context.absolutePos(new BlockPos(4, 1, 4));
		ServerPlayer player = GuardGameTest.playerAt(context, 4, 4);
		player.setPos(place.getX() + 0.5, place.getY(), place.getZ() - FAR_PLAYER);
		BlockPos between = place.north(FAR_PLAYER / 2);
		context.assertFalse(level.isLoaded(between), "the land between is not loaded before");
		NearBattles.isHidden(level, new Vec3d(place.getX(), place.getY(), place.getZ()));
		context.assertFalse(level.isLoaded(between), "the land between is not loaded after");
		context.succeed();
	}

	private static final String ENVIRONMENT = "civilizations:battles";
	private static final int FIRST_ID = 8831;
	private static final int FIGHT_TICKS = 1200;
	private static final int CHUNK = 16;
	private static final int CHUNKS_SETTLE_TICKS = 60;
	private static final int FARTHEST_BORDER = 320;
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

	@GameTest(environment = ENVIRONMENT, maxTicks = 1500)
	public void recorderGetsTheHitsOfANearBattle(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		AttackLog[] log = new AttackLog[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				fight[0] = new Fight(context, 10, BattleField.ARCHER, 4);
				fight[0].field.civ().hitRecorder().start();
				fight[0].near();
			})
			.thenExecuteAfter(200, () -> {
				log[0] = fight[0].field.civ().hitRecorder().stop().orElseThrow();
				context.assertTrue(log[0].size() > 0, "the log has attacks");
				context.assertFalse(fight[0].field.civ().hitRecorder().isRecording(), "the recorder stops");
			})
			.thenSucceed();
	}

	private static Vec3d loadedPlaceWithoutTicks(GameTestHelper context, Vec3d from) {
		ServerLevel level = context.getLevel();
		Vec3d outermost = null;
		for (int distance = 0; distance <= FARTHEST_BORDER; distance += CHUNK) {
			Vec3d place = from.add(new Vec3d(0, 0, -distance));
			BlockPos block = LevelGround.block(place);
			if (level.isLoaded(block) && !level.isPositionEntityTicking(block)) {
				outermost = place;
			} else if (outermost != null) {
				return outermost;
			}
		}
		throw context.assertionException("no loaded chunk without entity ticks");
	}

	@GameTest(environment = "civilizations:one_battle", maxTicks = 200)
	public void arrowInTheAirIsAMissAfter40Ticks(GameTestHelper context) {
		Battle[] battle = new Battle[1];
		SoldierArrow[] arrow = new SoldierArrow[1];
		Scenes.ready(context)
			.thenExecuteAfter(CHUNKS_SETTLE_TICKS, () -> {
				Fight fight = new Fight(context, 8, BattleField.ARCHER, 2);
				Vec3d place = loadedPlaceWithoutTicks(context, fight.battle.place);
				battle[0] = new Battle(fight.field.state().military.newId(), fight.battle.sides.get(0),
					fight.battle.sides.get(1), place, 0, 1);
				fight.field.state().military.battles.remove(fight.battle);
				fight.field.state().military.battles.add(battle[0]);
				Handover.toNear(context.getLevel().getServer(), battle[0]);
				arrow[0] = new SoldierArrow(context.getLevel(), fight.field.body(BattleField.soldier(fight.first, 0)),
					new ItemStack(Items.ARROW), ItemStack.EMPTY);
				arrow[0].setPos(Vectors.of(fight.field.place(8, 2)).add(0, 4, 0));
				arrow[0].setNoGravity(true);
				context.getLevel().addFreshEntity(arrow[0]);
			})
			.thenExecuteAfter(NearBattles.ARROW_TICKS - 5, () -> {
				context.assertTrue(battle[0].near, "the battle waits for the arrow");
				context.assertFalse(arrow[0].isRemoved(), "the arrow is in the air");
			})
			.thenExecuteAfter(10, () -> {
				context.assertFalse(battle[0].near, "the battle is far, place active: "
					+ context.getLevel().isPositionEntityTicking(LevelGround.block(battle[0].place)));
				context.assertTrue(arrow[0].isRemoved(), "the arrow is a miss");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:player_near_battle", maxTicks = 300)
	public void bodiesKeepAwayFromAPlayerExceptAfterALogin(GameTestHelper context) {
		Fight[] fight = new Fight[1];
		ServerPlayer[] player = new ServerPlayer[1];
		Vec3d[] recorded = new Vec3d[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				fight[0] = new Fight(context, 9, BattleField.SWORDSMAN, 2);
				fight[0].battle.near = false;
				recorded[0] = BattleField.soldier(fight[0].first, 0).position;
				player[0] = context.makeMockServerPlayerInLevel();
				TestCleanup.onFinish(context, () -> context.getLevel().getServer().getPlayerList().remove(player[0]));
				player[0].snapTo(Vectors.of(fight[0].field.place(8, 8)));
			})
			.thenExecuteAfter(2, () -> {
				fight[0].near();
				context.assertValueEqual(BattleField.soldier(fight[0].first, 0).position, recorded[0],
					"place directly after a login");
				fight[0].far();
				fight[0].field.state().military.battles.remove(fight[0].battle);
				fight[0].field.state().military.armies.remove(fight[0].first);
				fight[0].field.state().military.armies.remove(fight[0].second);
			})
			.thenExecuteAfter(NearBattles.ARRIVAL_TICKS + 5, () -> {
				fight[0].field.state().military.armies.add(fight[0].first);
				fight[0].field.state().military.armies.add(fight[0].second);
				fight[0].field.state().military.battles.add(fight[0].battle);
				Soldier soldier = BattleField.soldier(fight[0].first, 0);
				soldier.position = recorded[0];
				Vec3d at = Vectors.of(player[0].position());
				double before = recorded[0].horizontalDistance(at);
				fight[0].near();
				context.assertTrue(soldier.position.horizontalDistance(at) > before + CHUNK / 2.0,
					"the body appears farther from the player");
			})
			.thenSucceed();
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
