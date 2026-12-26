package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.military.body.ParachuteBody;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.military.craft.DryGround;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.air.Fall;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public final class ParachuteGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final String PARATROOPER = "civilizations:paratrooper";
	private static final int FIRST_ID = 8871;
	private static final double HEIGHT = 20;

	private static final class Scene {
		private final BattleField field;
		private final Army army;
		private final Soldier soldier;
		private final double ground;
		private double last;

		private Scene(GameTestHelper context, int id) {
			field = new BattleField(context, id);
			army = field.own(PARATROOPER, 1, 4, 4);
			soldier = BattleField.soldier(army, 0);
			ground = soldier.position.y();
			army.squads.getFirst().fall = new Fall(List.of(soldier.position), soldier.position, 0, false);
			soldier.position = soldier.position.add(new Vec3d(0, HEIGHT, 0));
			field.updateBodies();
			last = body().getY();
		}

		private SoldierBody body() {
			return field.body(soldier);
		}

		private void watch(GameTestHelper context) {
			double fallen = last - body().getY();
			last = body().getY();
			context.assertTrue(fallen <= Fall.SPEED + 0.01, "falls " + fallen + " blocks in one tick");
		}
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = 300)
	public void soldierComesDownOnAParachute(GameTestHelper context) {
		Scene[] scene = new Scene[1];
		Scenes.ready(context)
			.thenExecute(() -> {
				scene[0] = new Scene(context, FIRST_ID);
				SoldierBody body = scene[0].body();
				context.assertTrue(body.getY() > scene[0].ground + HEIGHT - 1, "the body starts in the air");
				context.assertTrue(body.getFirstPassenger() instanceof ParachuteBody, "the soldier has a parachute");
			})
			.thenExecuteFor((int) (HEIGHT / Fall.SPEED / 2), () -> scene[0].watch(context))
			.thenExecute(() -> context.assertTrue(scene[0].body().hangsOnAParachute(), "the soldier still falls"))
			.thenWaitUntil(() -> {
				context.assertTrue(!scene[0].body().hangsOnAParachute(), "the soldier lands");
				context.assertTrue(scene[0].body().getPassengers().isEmpty(), "the parachute goes away");
			})
			.thenExecute(() -> {
				context.assertValueEqual(scene[0].soldier.healthPart, 1.0, "health part");
				context.assertTrue(Math.abs(scene[0].body().getY() - scene[0].ground) < 0.5,
					"the soldier stands on the ground, " + scene[0].body().getY());
			})
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void soldierInAnAircraftHasNoBody(GameTestHelper context) {
		Scenes.ready(context)
			.thenExecute(() -> {
				BattleField field = new BattleField(context, FIRST_ID + 2);
				Army army = field.own(PARATROOPER, 1, 4, 4);
				army.squads.getFirst().aboard = true;
				field.updateBodies();
				context.assertTrue(!field.hasBody(BattleField.soldier(army, 0)), "no body in the aircraft");
			})
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT)
	public void onlyDryGroundIsAPlaceToLand(GameTestHelper context) {
		Scenes.ready(context)
			.thenExecute(() -> {
				context.setBlock(new BlockPos(3, 0, 3), Blocks.WATER);
				context.setBlock(new BlockPos(5, 0, 5), Blocks.LAVA);
				AirDrop.Ground ground = new DryGround(context.getLevel());
				context.assertTrue(isDry(context, ground, 7), "the floor is dry");
				context.assertTrue(!isDry(context, ground, 3), "water is not dry");
				context.assertTrue(!isDry(context, ground, 5), "lava is not dry");
				context.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
				context.setBlock(new BlockPos(5, 0, 5), Blocks.STONE);
			})
			.thenSucceed();
	}

	private static boolean isDry(GameTestHelper context, AirDrop.Ground ground, int at) {
		BlockPos pos = context.absolutePos(new BlockPos(at, 1, at));
		return ground.dry(pos.getX() + 0.5, pos.getZ() + 0.5).isPresent();
	}
}
