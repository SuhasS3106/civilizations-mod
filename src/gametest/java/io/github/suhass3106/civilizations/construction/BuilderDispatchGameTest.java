package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BuilderDispatchGameTest {
	private static final int OFFSET_WALL = 1200;
	private static final int OFFSET_ORDER = 1400;
	private static final int OFFSET_LEAVE = 1600;
	private static final int OFFSET_ROOF = 1800;
	private static final int OFFSET_BESIDE = 2000;
	private static final int CHUNK_SETTLE_TICKS = 20;
	private static final String STONE = "minecraft:stone";

	private static WorkItem place(BlockPos p, String block) {
		return new WorkItem(WorkKind.PLACE, new Pos(p.getX(), p.getY(), p.getZ()), block, 1);
	}

	private static CitizenEntity builder(Fixture fixture, Village village, BlockPos at) {
		Citizen citizen = new Citizen(village.newId(), "Ann", false, false);
		citizen.job = Job.BUILDER;
		citizen.jobOverride = Job.BUILDER;
		village.citizens.add(citizen);
		CitizenEntity body = CivEntities.CITIZEN.create(fixture.level, EntitySpawnReason.EVENT);
		body.bind(village.id, citizen.id);
		body.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		body.setPersistenceRequired();
		fixture.level.addFreshEntity(body);
		return body;
	}

	private static void finish(Fixture fixture, CitizenEntity body, ServerPlayer player) {
		body.discard();
		player.discard();
		fixture.forget();
	}

	@GameTest(setupTicks = 0, maxTicks = 700)
	public void builderStandingOnItsItemIsNotWalledIn(GameTestHelper context) {
		Fixture fixture = new Fixture(context, OFFSET_WALL);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9141);
			ServerPlayer player = fixture.player();
			BlockPos cell = fixture.at(8, 0, 8);
			CitizenEntity body = builder(fixture, village, cell);
			village.backlog.add(place(cell, STONE));
			village.backlog.add(place(cell.above(), STONE));
			context.succeedWhen(() -> {
				context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
				context.assertTrue(body.isAlive(), "builder alive");
				context.assertTrue(fixture.level.noCollision(body, body.getBoundingBox()), "builder is not inside a block");
				context.assertTrue(fixture.level.getBlockState(cell).is(Blocks.STONE), "item applied");
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 700)
	public void builderUnderARoofStaysBelowIt(GameTestHelper context) {
		Fixture fixture = new Fixture(context, OFFSET_ROOF);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9144);
			ServerPlayer player = fixture.player();
			BlockPos cell = fixture.at(8, 0, 8);
			for (int x = 5; x <= 11; x++) {
				for (int z = 5; z <= 11; z++) {
					fixture.level.setBlock(fixture.at(x, 3, z), Blocks.STONE.defaultBlockState(), 2);
				}
			}
			CitizenEntity body = builder(fixture, village, cell);
			double floorY = body.getY();
			village.backlog.add(place(cell, STONE));
			context.succeedWhen(() -> {
				context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
				context.assertTrue(body.isAlive(), "builder alive");
				context.assertTrue(Math.abs(body.getY() - floorY) < 1.5, "builder stays under the roof: " + body.getY());
				context.assertTrue(fixture.level.noCollision(body, body.getBoundingBox()), "builder is not inside a block");
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 700)
	public void builderBesideItsItemIsNotWalledIn(GameTestHelper context) {
		Fixture fixture = new Fixture(context, OFFSET_BESIDE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9145);
			ServerPlayer player = fixture.player();
			BlockPos column = fixture.at(8, 0, 8);
			CitizenEntity body = builder(fixture, village, column);
			body.setPos(column.getX() + 0.9, column.getY(), column.getZ() + 0.5);
			BlockPos item = column.east();
			village.backlog.add(place(item, STONE));
			context.succeedWhen(() -> {
				context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
				context.assertTrue(fixture.level.getBlockState(item).is(Blocks.STONE), "item applied");
				context.assertTrue(fixture.level.noCollision(body, body.getBoundingBox()), "builder is not inside a block");
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 700)
	public void itemsApplyInOrderAfterTheBuilderArrives(GameTestHelper context) {
		Fixture fixture = new Fixture(context, OFFSET_ORDER);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9142);
			ServerPlayer player = fixture.player();
			CitizenEntity body = builder(fixture, village, fixture.at(8, 0, 8));
			BlockPos far = fixture.at(15, 0, 8);
			BlockPos near = fixture.at(8, 0, 10);
			village.backlog.add(place(far, STONE));
			village.backlog.add(place(near, STONE));
			context.runAfterDelay(5, () -> {
				context.assertTrue(fixture.level.getBlockState(far).isAir(), "first item waits for the builder");
				context.assertTrue(village.backlog.size() == 2, "backlog holds both items");
			});
			context.succeedWhen(() -> {
				context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
				context.assertTrue(fixture.level.getBlockState(far).is(Blocks.STONE), "first item applied");
				context.assertTrue(fixture.level.getBlockState(near).is(Blocks.STONE), "second item applied");
				context.assertTrue(body.task().isEmpty(), "task cleared");
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 200)
	public void tasksClearWhenThePlayerLeaves(GameTestHelper context) {
		Fixture fixture = new Fixture(context, OFFSET_LEAVE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9143);
			ServerPlayer player = fixture.player();
			CitizenEntity body = builder(fixture, village, fixture.at(8, 0, 8));
			village.backlog.add(place(fixture.at(30, 0, 8), STONE));
			context.runAfterDelay(10, () -> {
				context.assertTrue(body.task().isPresent(), "builder has a task");
				player.setPos(new Vec3(player.getX() + 5000, player.getY(), player.getZ()));
				context.runAfterDelay(5, () -> {
					context.assertTrue(body.task().isEmpty(), "task cleared after the player left");
					finish(fixture, body, player);
					context.succeed();
				});
			});
		});
	}
}
