package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.DoorwayTraffic;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.SiteClaims;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BuilderDispatchGameTest {
	private static final int OFFSET_WALL = 1200;
	private static final int OFFSET_ORDER = 1400;
	private static final int OFFSET_LEAVE = 1600;
	private static final int OFFSET_ROOF = 1800;
	private static final int OFFSET_BESIDE = 2000;
	private static final int OFFSET_SCAFFOLD = 2200;
	private static final int OFFSET_TALL_TOWER = 2400;
	private static final int OFFSET_ATTIC_HOUSE = 2600;
	private static final int OFFSET_OPEN_HOUSE = 2800;
	private static final int OFFSET_TWO_BUILDERS = 3000;
	private static final int OFFSET_DOORWAY = 3200;
	private static final int OFFSET_DOOR = 3400;
	private static final int OFFSET_SEAL = 3600;
	private static final int OFFSET_CARPET = 3800;
	private static final int OFFSET_CARPET_CHOKE = 4000;
	private static final int OFFSET_CARPET_ALONE = 4200;
	private static final int OFFSET_OLD_TASK = 4400;
	private static final int HOUSE_MIN = 6;
	private static final int HOUSE_MAX = 12;
	private static final int HOUSE_DOOR_X = 9;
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
	public void builderWithATaskThatNobodyClaimedGetsNewWork(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_OLD_TASK);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9157);
			ServerPlayer player = fixture.player();
			CitizenEntity body = builder(fixture, village, fixture.at(8, 0, 8));
			body.assign(place(fixture.at(8, 40, 8), STONE));
			BlockPos cell = fixture.at(8, 0, 10);
			village.backlog.add(place(cell, STONE));
			context.succeedWhen(() -> {
				context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
				context.assertTrue(fixture.level.getBlockState(cell).is(Blocks.STONE), "item applied");
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 700)
	public void builderStandingOnItsItemIsNotWalledIn(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_WALL);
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
		Fixture fixture = Fixture.fenced(context, OFFSET_ROOF);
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
		Fixture fixture = Fixture.fenced(context, OFFSET_BESIDE);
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
		Fixture fixture = Fixture.fenced(context, OFFSET_ORDER);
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
		Fixture fixture = Fixture.fenced(context, OFFSET_LEAVE);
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

	@GameTest(setupTicks = 0, maxTicks = 1100)
	public void builderPlacesClimbsAndTearsDownScaffoldingForTallRoof(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_SCAFFOLD);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9146);
			ServerPlayer player = fixture.player();
			for (int y = 0; y <= 4; y++) {
				for (int x = 8; x <= 10; x++) {
					for (int z = 8; z <= 10; z++) {
						fixture.level.setBlock(fixture.at(x, y, z), Blocks.STONE.defaultBlockState(), 2);
					}
				}
			}
			CitizenEntity body = builder(fixture, village, fixture.at(4, 0, 9));
			double floorY = body.getY();
			BlockPos roofA = fixture.at(8, 5, 9);
			BlockPos roofB = fixture.at(9, 5, 9);
			BlockPos roofC = fixture.at(10, 5, 9);
			BlockPos roofPeak = fixture.at(9, 6, 9);
			village.backlog.add(place(roofA, STONE));
			village.backlog.add(place(roofB, STONE));
			village.backlog.add(place(roofC, STONE));
			village.backlog.add(place(roofPeak, STONE));
			AtomicBoolean sawScaffolding = new AtomicBoolean();
			context.succeedWhen(() -> {
				if (!village.scaffolding.isEmpty()) {
					sawScaffolding.set(true);
				}
				context.assertTrue(sawScaffolding.get(), "builder placed scaffolding");
				context.assertTrue(village.backlog.isEmpty(), "backlog empty: size=" + village.backlog.size()
					+ " scaf=" + village.scaffolding.size()
					+ " body=" + body.position());
				context.assertTrue(fixture.level.getBlockState(roofA).is(Blocks.STONE), "roofA placed");
				context.assertTrue(fixture.level.getBlockState(roofB).is(Blocks.STONE), "roofB placed");
				context.assertTrue(fixture.level.getBlockState(roofC).is(Blocks.STONE), "roofC placed");
				context.assertTrue(fixture.level.getBlockState(roofPeak).is(Blocks.STONE), "roofPeak placed");
				context.assertTrue(village.scaffolding.isEmpty(), "tracked scaffolding torn down: " + village.scaffolding.size());
				context.assertTrue(Math.abs(body.getY() - floorY) < 1.5, "builder back on ground: " + body.getY());
				for (int x = 4; x <= 14; x++) {
					for (int y = 0; y <= 8; y++) {
						for (int z = 4; z <= 14; z++) {
							context.assertTrue(!fixture.level.getBlockState(fixture.at(x, y, z)).is(Blocks.SCAFFOLDING),
								"no scaffolding remains at " + x + "," + y + "," + z);
						}
					}
				}
				int droppedScaffolding = fixture.level.getEntitiesOfClass(ItemEntity.class,
					new AABB(fixture.at(9, 4, 9)).inflate(8)).stream()
					.filter(e -> e.getItem().is(Items.SCAFFOLDING))
					.mapToInt(e -> e.getItem().getCount())
					.sum();
				context.assertValueEqual(droppedScaffolding, 0, "no dropped scaffolding items");
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 4000)
	public void builderComesDownAfterRoofingOverAnAtticFloor(GameTestHelper context) {
		roofHouse(context, OFFSET_ATTIC_HOUSE, 9148, true, false);
	}

	@GameTest(setupTicks = 0, maxTicks = 5000)
	public void builderKeepsScaffoldingOutOfAnOpenHouse(GameTestHelper context) {
		roofHouse(context, OFFSET_OPEN_HOUSE, 9149, false, false);
	}

	@GameTest(setupTicks = 0, maxTicks = 5000)
	public void twoBuildersShareTowersInsteadOfBuildingThemSideBySide(GameTestHelper context) {
		roofHouse(context, OFFSET_TWO_BUILDERS, 9790, false, true);
	}

	static String vitals(CitizenEntity body) {
		ServerLevel level = (ServerLevel) body.level();
		return " removed " + body.getRemovalReason() + " age " + body.tickCount + " ground " + body.onGround() + " path done " + body.getNavigation().isDone()
			+ " speed " + body.getDeltaMovement() + " ticking " + level.isPositionEntityTicking(body.blockPosition())
			+ " asleep " + body.isSleeping();
	}

	private static String activity(CitizenEntity body) {
		List<String> goals = body.getGoalSelector().getAvailableGoals().stream().filter(goal -> goal.isRunning())
			.map(goal -> goal.getGoal().getClass().getSimpleName()).toList();
		List<String> monsters = body.level().getEntitiesOfClass(Monster.class, body.getBoundingBox().inflate(24))
			.stream().map(monster -> monster.getType().toShortString()).toList();
		CivServer civ = CivServer.get(body.level().getServer());
		Optional<SiteClaims> claims = Optional.ofNullable(civ.siteClaims().get(body.villageId()));
		return goals + vitals(body) + " time " + body.level().getOverworldClockTime() + " monsters " + monsters
			+ " task " + body.task() + " claim " + claims.flatMap(c -> c.claimOf(body.citizenId()))
			+ " reached " + claims.map(SiteClaims::reached)
			+ " watched " + body.village().map(v -> BuilderDispatch.watched((ServerLevel) body.level(), civ, v))
			+ " registered " + civ.bodies().body(body.villageId(), body.citizenId()).filter(b -> b == body).isPresent();
	}

	private static void roofHouse(GameTestHelper context, int offset, int villageId, boolean atticFloor,
			boolean secondBuilder) {
		Fixture fixture = Fixture.fenced(context, offset);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(villageId);
			ServerPlayer player = fixture.player();
			buildHouseShell(fixture, village, atticFloor);
			CitizenEntity body = builder(fixture, village, fixture.at(3, 0, 9));
			Optional<CitizenEntity> second = secondBuilder
				? Optional.of(builder(fixture, village, fixture.at(3, 0, 10)))
				: Optional.empty();
			double floorY = body.getY();
			for (int row = 0; row <= 3; row++) {
				for (int x = HOUSE_MIN; x <= HOUSE_MAX; x++) {
					village.backlog.add(place(fixture.at(x, 4 + row, HOUSE_MIN + row), STONE));
					if (row < 3) {
						village.backlog.add(place(fixture.at(x, 4 + row, HOUSE_MAX - row), STONE));
					}
				}
			}
			Set<BlockPos> columnsUsed = new HashSet<>();
			Set<BlockPos> towers = new HashSet<>();
			context.succeedWhen(() -> {
				for (Pos p : village.scaffolding) {
					columnsUsed.add(new BlockPos(p.x() - fixture.base.getX(), 0, p.z() - fixture.base.getZ()));
					if (village.scaffolding.contains(new Pos(p.x(), p.y() + 1, p.z()))) {
						towers.add(new BlockPos(p.x() - fixture.base.getX(), 0, p.z() - fixture.base.getZ()));
					}
				}
				List<BlockPos> sideBySide = towers.stream()
					.filter(a -> towers.stream().anyMatch(b -> !a.equals(b)
						&& Math.abs(a.getX() - b.getX()) <= 1 && Math.abs(a.getZ() - b.getZ()) <= 1))
					.toList();
				context.assertTrue(sideBySide.isEmpty(), "towers side by side: " + sideBySide);
				List<BlockPos> inside = columnsUsed.stream()
					.filter(c -> c.getX() > HOUSE_MIN && c.getX() < HOUSE_MAX && c.getZ() > HOUSE_MIN && c.getZ() < HOUSE_MAX)
					.toList();
				context.assertTrue(inside.isEmpty(), "scaffolding inside the house: " + inside);
				context.assertTrue(village.backlog.isEmpty(), "backlog empty: " + village.backlog.size()
					+ " body=" + body.blockPosition().subtract(fixture.base) + " doing=" + activity(body)
					+ " second doing=" + second.map(BuilderDispatchGameTest::activity) + " columns=" + columnsUsed + " left="
					+ village.backlog.stream().map(w -> (w.pos().x() - fixture.base.getX()) + "," + (w.pos().y() - fixture.base.getY())
						+ "," + (w.pos().z() - fixture.base.getZ())).toList());
				context.assertTrue(village.scaffolding.isEmpty(), "scaffolding torn down: " + village.scaffolding.stream()
					.map(p -> new BlockPos(p.x(), p.y(), p.z()).subtract(fixture.base)).toList()
					+ " body=" + body.blockPosition().subtract(fixture.base)
					+ " second=" + second.map(o -> o.blockPosition().subtract(fixture.base)));
				context.assertTrue(Math.abs(body.getY() - floorY) < 1.5,
					"builder back on ground: " + body.blockPosition().subtract(fixture.base) + " columns=" + columnsUsed);
				second.ifPresent(other -> context.assertTrue(Math.abs(other.getY() - floorY) < 1.5,
					"second builder back on ground: " + other.blockPosition().subtract(fixture.base)));
				second.ifPresent(Entity::discard);
				finish(fixture, body, player);
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 2400)
	public void enclosedBuilderWalksOutAndClosesTheHouseBehindIt(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_SEAL);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9153);
			ServerPlayer player = fixture.player();
			buildHouseShell(fixture, village, false);
			fixture.level.setBlock(fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX), Blocks.STONE.defaultBlockState(), 2);
			fixture.level.setBlock(fixture.at(HOUSE_DOOR_X, 1, HOUSE_MAX), Blocks.STONE.defaultBlockState(), 2);
			BlockPos gap = fixture.at(HOUSE_DOOR_X, 4, HOUSE_DOOR_X);
			for (int x = HOUSE_MIN; x <= HOUSE_MAX; x++) {
				for (int z = HOUSE_MIN; z <= HOUSE_MAX; z++) {
					BlockPos roof = fixture.at(x, 4, z);
					if (!roof.equals(gap)) {
						fixture.level.setBlock(roof, Blocks.STONE.defaultBlockState(), 2);
					}
				}
			}
			CitizenEntity body = builder(fixture, village, fixture.at(HOUSE_DOOR_X, 0, HOUSE_DOOR_X));
			BlockPos elsewhere = fixture.at(2, 0, 2);
			village.backlog.add(place(gap, STONE));
			village.backlog.add(place(elsewhere, STONE));
			Vec3[] last = {body.position()};
			boolean[] jumped = {false};
			context.succeedWhen(() -> {
				jumped[0] |= body.position().distanceTo(last[0]) > 1.5;
				last[0] = body.position();
				context.assertFalse(jumped[0], "the builder moved without a teleport");
				context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
				context.assertTrue(fixture.level.getBlockState(gap).is(Blocks.STONE), "roof gap closed");
				context.assertTrue(fixture.level.getBlockState(elsewhere).is(Blocks.STONE), "other work done");
				for (int x = HOUSE_MIN; x <= HOUSE_MAX; x++) {
					for (int z = HOUSE_MIN; z <= HOUSE_MAX; z++) {
						boolean wall = x == HOUSE_MIN || x == HOUSE_MAX || z == HOUSE_MIN || z == HOUSE_MAX;
						for (int y = 0; wall && y <= 4; y++) {
							context.assertTrue(fixture.level.getBlockState(fixture.at(x, y, z)).is(Blocks.STONE),
								"wall closed again at " + x + " " + y + " " + z);
						}
					}
				}
				BlockPos where = body.blockPosition().subtract(fixture.base);
				boolean inside = where.getX() >= HOUSE_MIN && where.getX() <= HOUSE_MAX
					&& where.getZ() >= HOUSE_MIN && where.getZ() <= HOUSE_MAX && where.getY() <= 3;
				context.assertFalse(inside, "builder left the house before it was sealed: " + where);
				finish(fixture, body, player);
			});
		});
	}

	private static void buildHouseShell(Fixture fixture, Village village, boolean atticFloor) {
		Set<Pos> footprint = new HashSet<>();
		for (int x = HOUSE_MIN; x <= HOUSE_MAX; x++) {
			for (int z = HOUSE_MIN; z <= HOUSE_MAX; z++) {
				BlockPos column = fixture.at(x, 0, z);
				footprint.add(new Pos(column.getX(), column.getY(), column.getZ()));
				boolean wall = x == HOUSE_MIN || x == HOUSE_MAX || z == HOUSE_MIN || z == HOUSE_MAX;
				boolean doorway = x == HOUSE_DOOR_X && z == HOUSE_MAX;
				for (int y = 0; y <= 3; y++) {
					boolean solid = (wall && !(doorway && y <= 1)) || (atticFloor && y == 3);
					if (solid) {
						fixture.level.setBlock(fixture.at(x, y, z), Blocks.STONE.defaultBlockState(), 2);
					}
				}
			}
		}
		BlockPos origin = fixture.at(HOUSE_MIN, 0, HOUSE_MIN);
		village.buildings.add(new Building(village.newId(), "civilizations:house", 1,
			new Pos(origin.getX(), origin.getY(), origin.getZ()), 0, footprint, 1, 0));
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void citizensPassEachOtherInADoorway(GameTestHelper context) {
		crossDoorway(context, OFFSET_DOORWAY, 9151, false, false);
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void citizensPassEachOtherThroughAClosedDoor(GameTestHelper context) {
		crossDoorway(context, OFFSET_DOOR, 9152, true, false);
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void citizensPassEachOtherThroughADoorBesideACarpet(GameTestHelper context) {
		crossDoorway(context, OFFSET_CARPET, 9154, true, true);
	}

	@GameTest(setupTicks = 0, maxTicks = 300)
	public void aCitizenOnACarpetFitsUnderADoorFrame(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_CARPET_ALONE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9156);
			buildHouseShell(fixture, village, false);
			layCarpet(fixture);
			CitizenEntity body = builder(fixture, village, fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX - 2));
			BlockPos out = fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX + 4);
			context.succeedWhen(() -> {
				walkTowards(body, out);
				context.assertTrue(body.getZ() > fixture.base.getZ() + HOUSE_MAX + 1.5,
					"the citizen went out: " + body.position().subtract(Vec3.atLowerCornerOf(fixture.base)));
				body.discard();
				fixture.forget();
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void aCarpetIsNotPartOfTheDoorway(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_CARPET_CHOKE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9155);
			buildHouseShell(fixture, village, false);
			layCarpet(fixture);
			BlockPos doorway = fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX);
			CitizenEntity body = builder(fixture, village, fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX - 2));
			body.setOnGround(true);
			walkTowards(body, doorway.south(4));
			DoorwayTraffic.Chokepoint choke = DoorwayTraffic.upcoming(body).orElseThrow();
			context.assertValueEqual(choke.run(), Set.of(doorway), "cells of the doorway");
			body.discard();
			fixture.forget();
			context.succeed();
		});
	}

	private static void layCarpet(Fixture fixture) {
		for (int x = HOUSE_DOOR_X - 1; x <= HOUSE_DOOR_X + 1; x++) {
			for (int z = HOUSE_MIN + 1; z < HOUSE_MAX; z++) {
				fixture.level.setBlock(fixture.at(x, 0, z), Blocks.CARPET.red().defaultBlockState(), 2);
			}
		}
	}

	private static void crossDoorway(GameTestHelper context, int offset, int villageId, boolean door, boolean carpet) {
		Fixture fixture = Fixture.fenced(context, offset);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(villageId);
			ServerPlayer player = fixture.player();
			buildHouseShell(fixture, village, false);
			if (carpet) {
				layCarpet(fixture);
			}
			if (door) {
				BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
				fixture.level.setBlock(fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX),
					lower.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
				fixture.level.setBlock(fixture.at(HOUSE_DOOR_X, 1, HOUSE_MAX),
					lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
			}
			CitizenEntity inside = builder(fixture, village, fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX - 2));
			CitizenEntity outside = builder(fixture, village, fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX + 2));
			BlockPos out = fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX + 4);
			BlockPos in = fixture.at(HOUSE_DOOR_X, 0, HOUSE_MAX - 4);
			context.succeedWhen(() -> {
				walkTowards(inside, out);
				walkTowards(outside, in);
				String where = " inside=" + inside.position().subtract(Vec3.atLowerCornerOf(fixture.base))
					+ " outside=" + outside.position().subtract(Vec3.atLowerCornerOf(fixture.base));
				context.assertTrue(inside.getZ() > HOUSE_MAX + fixture.base.getZ() + 1.5, "inside citizen went out:" + where);
				context.assertTrue(outside.getZ() < HOUSE_MAX + fixture.base.getZ() - 1.5, "outside citizen went in:" + where);
				inside.discard();
				outside.discard();
				player.discard();
				fixture.forget();
			});
		});
	}

	private static void walkTowards(CitizenEntity body, BlockPos goal) {
		BlockPos current = body.getNavigation().getTargetPos();
		if (body.getNavigation().isDone() || current == null || !current.equals(goal)) {
			body.getNavigation().moveTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, 0.6);
		}
	}

	@GameTest(setupTicks = 0, maxTicks = 1400)
	public void builderTearsDownTallTowerFromGround(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_TALL_TOWER);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9147);
			ServerPlayer player = fixture.player();
			for (int y = 0; y <= 9; y++) {
				for (int x = 8; x <= 9; x++) {
					for (int z = 8; z <= 9; z++) {
						fixture.level.setBlock(fixture.at(x, y, z), Blocks.STONE.defaultBlockState(), 2);
					}
				}
			}
			CitizenEntity body = builder(fixture, village, fixture.at(4, 0, 8));
			double floorY = body.getY();
			BlockPos capA = fixture.at(8, 10, 8);
			BlockPos capB = fixture.at(8, 11, 8);
			village.backlog.add(place(capA, STONE));
			village.backlog.add(place(capB, STONE));
			AtomicBoolean sawTallScaffolding = new AtomicBoolean();
			context.succeedWhen(() -> {
				for (Pos p : village.scaffolding) {
					if (p.y() - (int) Math.floor(floorY) >= 7) {
						sawTallScaffolding.set(true);
					}
				}
				context.assertTrue(sawTallScaffolding.get(), "builder stacked tall scaffolding");
				context.assertTrue(village.backlog.isEmpty(), "backlog empty");
				context.assertTrue(fixture.level.getBlockState(capA).is(Blocks.STONE), "capA placed");
				context.assertTrue(fixture.level.getBlockState(capB).is(Blocks.STONE), "capB placed");
				context.assertTrue(village.scaffolding.isEmpty(), "tall scaffolding torn down: " + village.scaffolding.size());
				context.assertTrue(Math.abs(body.getY() - floorY) < 1.5, "builder back on ground: " + body.getY());
				for (int x = 4; x <= 13; x++) {
					for (int y = 0; y <= 11; y++) {
						for (int z = 4; z <= 13; z++) {
							context.assertTrue(!fixture.level.getBlockState(fixture.at(x, y, z)).is(Blocks.SCAFFOLDING),
								"no scaffolding remains at " + x + "," + y + "," + z);
						}
					}
				}
				int droppedScaffolding = fixture.level.getEntitiesOfClass(ItemEntity.class,
					new AABB(fixture.at(8, 5, 8)).inflate(10)).stream()
					.filter(e -> e.getItem().is(Items.SCAFFOLDING))
					.mapToInt(e -> e.getItem().getCount())
					.sum();
				context.assertValueEqual(droppedScaffolding, 0, "no dropped scaffolding items");
				finish(fixture, body, player);
			});
		});
	}
}
