package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.train.TrainEntity;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.phys.Vec3;

public final class TrainBodiesGameTest {
	private static final List<CarKind> CARS = List.of(CarKind.LOCOMOTIVE, CarKind.COACH);

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void dockedTrainShowsAllCars(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 0, CARS, true);
		h.succeedWhen(() -> h.assertValueEqual(line.entities().size(), 2, "cars shown"));
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void onlyTickingCarsShow(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 1, CARS, false);
		h.startSequence()
			.thenWaitUntil(() -> {
				h.assertTrue(line.frontTicking(), "front chunk not ticking yet");
				h.assertValueEqual(line.entities().size(), 1, "cars shown");
			})
			.thenExecute(() -> {
				h.assertFalse(line.rearTicking(), "rear chunk ticks");
				h.assertValueEqual(line.entities().get(0).carIndex(), 0, "front car shown");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void reloadMakesNoDuplicate(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 2, CARS, true);
		h.startSequence()
			.thenWaitUntil(() -> h.assertValueEqual(line.entities().size(), 2, "cars shown"))
			.thenExecute(() -> line.entities().forEach(e -> e.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK)))
			.thenIdle(3)
			.thenExecute(() -> {
				List<TrainEntity> cars = line.entities();
				h.assertValueEqual(cars.size(), 2, "cars after reload");
				h.assertTrue(cars.get(0).carIndex() != cars.get(1).carIndex(), "one entity for each car");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void removedTrainLosesItsEntities(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 3, CARS, true);
		h.startSequence()
			.thenWaitUntil(() -> h.assertValueEqual(line.entities().size(), 2, "cars shown"))
			.thenExecute(() -> TrainLine.civ(h).state().rail.trains.remove(line.train))
			.thenIdle(2)
			.thenExecute(() -> h.assertValueEqual(line.entities().size(), 0, "cars left"))
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void trainPushesAMobWithoutDamage(GameTestHelper h) {
		TrainLine line = TrainLine.far(h, 4, CARS, true);
		Pig[] pig = new Pig[1];
		h.startSequence()
			.thenWaitUntil(() -> h.assertValueEqual(line.entities().size(), 2, "cars shown"))
			.thenExecute(() -> {
				TrainEntity front = line.entities().stream().filter(e -> e.carIndex() == 0).findFirst().orElseThrow();
				Vec3 nose = front.position().add(CarKind.LOCOMOTIVE.length() / 2, 0, 0.2);
				pig[0] = EntityTypes.PIG.create(h.getLevel(), EntitySpawnReason.EVENT);
				pig[0].snapTo(nose.x, nose.y, nose.z, 0, 0);
				h.getLevel().addFreshEntity(pig[0]);
				line.train.velocity = 0.5;
			})
			.thenIdle(10)
			.thenExecute(() -> {
				line.train.velocity = 0;
				h.assertTrue(Math.abs(pig[0].getZ() - line.z) > 0.5, "pig pushed aside: " + (pig[0].getZ() - line.z));
				h.assertValueEqual(pig[0].getHealth(), pig[0].getMaxHealth(), "pig health");
				pig[0].discard();
			})
			.thenSucceed();
	}
}
