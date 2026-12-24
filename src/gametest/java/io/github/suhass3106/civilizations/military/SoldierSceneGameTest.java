package io.github.suhass3106.civilizations.military;

import com.mojang.logging.LogUtils;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import org.slf4j.Logger;

public final class SoldierSceneGameTest {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int FIRST_ID = 9601;
	private static final int FIGHT_TICKS = 400;
	private static final int CLOSED_TICKS = 300;

	private static void fight(GameTestHelper context, String name, Function<GameTestHelper, Scenes> place,
			Consumer<Scenes> people, boolean enemiesMustDie) {
		AtomicReference<Scenes> scene = new AtomicReference<>();
		int[] ticks = {0};
		Scenes.ready(context)
			.thenExecute(() -> {
				scene.set(place.apply(context));
				people.accept(scene.get());
			})
			.thenWaitUntil(() -> {
				scene.get().sample();
				ticks[0]++;
				boolean over = enemiesMustDie ? scene.get().enemiesAreDead() || ticks[0] >= FIGHT_TICKS
					: ticks[0] >= CLOSED_TICKS;
				context.assertTrue(over, "the scene runs");
			})
			.thenExecute(() -> {
				Set<String> signs = scene.get().counters.overTheLimit();
				LOGGER.info("SCENE {}: {} | over the limit: {}", name, scene.get().counters, signs);
				context.assertTrue(!enemiesMustDie || scene.get().enemiesAreDead(), "the enemies are dead");
				context.assertTrue(signs.isEmpty(), name + ": " + signs + " " + scene.get().counters);
			})
			.thenSucceed();
	}

	private static void line(Scenes scene, int count, int z) {
		for (int i = 0; i < count; i++) {
			scene.guard(4 + i, z);
		}
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void sixAgainstThreeOnOpenGround(GameTestHelper context) {
		fight(context, "open", c -> Scenes.open(c, FIRST_ID), scene -> {
			line(scene, 6, 3);
			for (int i = 0; i < 3; i++) {
				scene.enemy(5 + 3 * i, 1, 13, true);
			}
		}, true);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void eightAtOneDoor(GameTestHelper context) {
		fight(context, "door", c -> Scenes.door(c, FIRST_ID + 1), scene -> {
			line(scene, 8, 4);
			scene.enemy(8, 1, 15, false);
		}, true);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void aBridgeOfOneBlock(GameTestHelper context) {
		fight(context, "bridge", c -> Scenes.bridge(c, FIRST_ID + 2), scene -> {
			line(scene, 6, 4);
			for (int i = 0; i < 4; i++) {
				scene.enemy(6 + i, 1, 16, true);
			}
		}, true);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void anEnemyOnAPillarWithoutAnArcher(GameTestHelper context) {
		fight(context, "pillar without an archer", c -> Scenes.pillar(c, FIRST_ID + 3), scene -> {
			line(scene, 2, 6);
			scene.enemy(8, 5, 14, false);
		}, false);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void anEnemyOnAPillarWithAnArcher(GameTestHelper context) {
		fight(context, "pillar with an archer", c -> Scenes.pillar(c, FIRST_ID + 4), scene -> {
			line(scene, 3, 6);
			scene.enemy(8, 5, 14, false);
		}, true);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void aGuardInAPit(GameTestHelper context) {
		fight(context, "pit", c -> Scenes.pit(c, FIRST_ID + 5), scene -> {
			scene.guard(4, 4);
			scene.enemy(12, 5, 12, false).setNoGravity(true);
		}, false);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 700, manualOnly = true)
	public void aClosedWall(GameTestHelper context) {
		fight(context, "closed wall", c -> Scenes.closedWall(c, FIRST_ID + 6), scene -> {
			line(scene, 6, 4);
			scene.enemy(8, 1, 15, false);
			context.runAfterDelay(15, scene::closeTheWall);
		}, false);
	}
}
