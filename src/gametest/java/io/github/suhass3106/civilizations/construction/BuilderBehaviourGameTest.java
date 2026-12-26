package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

public final class BuilderBehaviourGameTest {
	private static final int OFFSET_HOUSE = 4400;
	private static final int OFFSET_DETOUR = 4600;
	private static final int OFFSET_TOWER = 4800;
	private static final int OFFSET_DEATH = 5000;
	private static final int OFFSET_DROPPED = 5200;
	private static final int OFFSET_UNREACHABLE = 5400;
	private static final int OFFSET_RETURN = 5600;
	private static final int OFFSET_REAL = 5800;
	private static final int OFFSET_DOOR = 6600;
	private static final int TOWER_SIZE = 5;
	private static final int TOWER_TOP = 10;
	private static final int CHUNK_SETTLE_TICKS = 20;
	private static final int MIN = 8;
	private static final int MAX = 18;
	private static final int MIDDLE = 13;
	private static final int ROOF = 5;
	private static final String STONE = "minecraft:stone";

	private static final class Watch {
		private static final double MAX_STEP = 1.5;
		private static final double MAX_ARM = 5.1;
		private static final int MAX_REPORTED = 8;
		private final Fixture fixture;
		private final List<CitizenEntity> builders;
		private final Set<Pos> missing;
		private final Map<CitizenEntity, Vec3> last = new HashMap<>();
		private final Map<CitizenEntity, Integer> still = new HashMap<>();
		private int jumps;
		private int remotePlacements;
		private int longestStill;
		private int ticks;
		private double walked;
		private String stillReport = "";

		private Watch(Fixture fixture, List<CitizenEntity> builders, Set<Pos> template) {
			this.fixture = fixture;
			this.builders = builders;
			this.missing = new HashSet<>(template);
		}

		private void tick() {
			if (missing.isEmpty()) {
				return;
			}
			ticks++;
			for (CitizenEntity body : builders) {
				Vec3 now = body.position();
				Vec3 before = last.put(body, now);
				if (before == null) {
					continue;
				}
				double step = now.distanceTo(before);
				walked += step;
				if (step > MAX_STEP) {
					jumps++;
				}
				int stillFor = step > 0.01 || body.swinging ? 0 : still.getOrDefault(body, 0) + 1;
				still.put(body, stillFor);
				if (stillFor > longestStill) {
					longestStill = stillFor;
					stillReport = "end=" + ticks + " task=" + body.task().map(WorkItem::pos)
						+ " at=" + body.blockPosition().toShortString() + " waiting=" + fixture.village.backlog.size()
						+ BuilderDispatchGameTest.vitals(body);
				}
			}
			missing.removeIf(pos -> {
				BlockPos block = Positions.toBlockPos(pos);
				if (fixture.level.getBlockState(block).isAir()
						|| fixture.level.getBlockState(block).is(Blocks.SCAFFOLDING)) {
					return false;
				}
				if (builders.stream().noneMatch(b -> b.getEyePosition().distanceTo(Vec3.atCenterOf(block)) <= MAX_ARM)) {
					remotePlacements++;
				}
				return true;
			});
		}

		private String report() {
			return "jumps=" + jumps + " remotePlacements=" + remotePlacements + " longestStill=" + longestStill
				+ " ticks=" + ticks + " walked=" + Math.round(walked) + " missing=" + missing.size() + " "
				+ missing.stream().limit(MAX_REPORTED)
					.map(p -> Positions.toBlockPos(p).subtract(fixture.base).toShortString()).toList()
				+ " longest still: " + stillReport;
		}
	}

	static CitizenEntity builder(Fixture fixture, Village village, BlockPos at) {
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

	private static Map<Pos, String> house(Fixture fixture) {
		Map<Pos, String> template = new HashMap<>();
		for (int x = MIN; x <= MAX; x++) {
			for (int z = MIN; z <= MAX; z++) {
				template.put(Positions.toPos(fixture.at(x, 0, z)), STONE);
				template.put(Positions.toPos(fixture.at(x, ROOF, z)), STONE);
				boolean outer = x == MIN || x == MAX || z == MIN || z == MAX;
				for (int y = 1; y < ROOF; y++) {
					boolean opening = y <= 2 && (x == MIDDLE && z == MAX || x == MIN + 1 && z == MIDDLE);
					if ((outer || z == MIDDLE) && !opening) {
						template.put(Positions.toPos(fixture.at(x, y, z)), STONE);
					}
				}
			}
		}
		return template;
	}

	private static Set<Pos> footprint(Fixture fixture) {
		Set<Pos> footprint = new HashSet<>();
		for (int x = MIN; x <= MAX; x++) {
			for (int z = MIN; z <= MAX; z++) {
				footprint.add(Positions.toPos(fixture.at(x, 0, z)));
			}
		}
		return footprint;
	}

	@GameTest(setupTicks = 0, maxTicks = 9000)
	public void watchedHouseIsBuiltOnlyByBuilders(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_HOUSE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9160);
			ServerPlayer player = fixture.player();
			Map<Pos, String> template = house(fixture);
			Set<Pos> footprint = footprint(fixture);
			village.buildings.add(new Building(village.newId(), "civilizations:house", 1,
				Positions.toPos(fixture.at(MIN, 0, MIN)), 0, footprint, 1, 0));
			village.backlog.addAll(ConstructionPlanner.planNew(template, footprint, 0,
				fixture.floorY, Set.of(), new WorldTerrain(fixture.level)));
			List<CitizenEntity> builders = new ArrayList<>();
			builders.add(builder(fixture, village, fixture.at(4, 0, 10)));
			builders.add(builder(fixture, village, fixture.at(4, 0, 12)));
			Watch watch = new Watch(fixture, builders, template.keySet());
			context.succeedWhen(() -> {
				watch.tick();
				context.assertTrue(village.backlog.isEmpty() && watch.missing.isEmpty(),
					"house complete: backlog=" + village.backlog.size() + " " + watch.report());
				context.assertTrue(watch.jumps == 0 && watch.remotePlacements == 0, watch.report());
				context.assertTrue(village.scaffolding.isEmpty(), "scaffolding removed: " + village.scaffolding.size());
				System.out.println("BUILDER-BEHAVIOUR house " + watch.report());
				builders.forEach(Entity::discard);
				player.discard();
				fixture.forget();
			});
		});
	}

	private static WorkItem stone(Fixture fixture, int x, int y, int z) {
		return new WorkItem(WorkKind.PLACE, Positions.toPos(fixture.at(x, y, z)), STONE, 1);
	}

	private static Map<Pos, String> tower(Fixture fixture) {
		Map<Pos, String> template = new HashMap<>();
		for (int x = MIN; x < MIN + TOWER_SIZE; x++) {
			for (int z = MIN; z < MIN + TOWER_SIZE; z++) {
				boolean outer = x == MIN || x == MIN + TOWER_SIZE - 1 || z == MIN || z == MIN + TOWER_SIZE - 1;
				boolean floor = MIN + 1 <= x && x < MIN + TOWER_SIZE - 1 && !outer;
				for (int y = 0; y <= TOWER_TOP; y++) {
					boolean doorway = x == MIN + 2 && z == MIN && (y == 1 || y == 2);
					if (outer && !doorway || floor && (y == 0 || y == TOWER_TOP)) {
						template.put(Positions.toPos(fixture.at(x, y, z)), STONE);
					}
				}
			}
		}
		return template;
	}

	@GameTest(setupTicks = 0, maxTicks = 9000)
	public void watchedTallTowerIsBuiltOnlyByBuilders(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_TOWER);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9162);
			ServerPlayer player = fixture.player();
			Map<Pos, String> template = tower(fixture);
			Set<Pos> footprint = new HashSet<>();
			template.keySet().stream().filter(p -> p.y() == fixture.at(0, 0, 0).getY()).forEach(footprint::add);
			village.buildings.add(new Building(village.newId(), "civilizations:tower", 1,
				Positions.toPos(fixture.at(MIN, 0, MIN)), 0, footprint, 1, 0));
			village.backlog.addAll(ConstructionPlanner.planNew(template, footprint, 0,
				fixture.floorY, Set.of(), new WorldTerrain(fixture.level)));
			List<CitizenEntity> builders = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				builders.add(builder(fixture, village, fixture.at(4, 0, 8 + i)));
			}
			Watch watch = new Watch(fixture, builders, template.keySet());
			context.succeedWhen(() -> {
				watch.tick();
				context.assertTrue(village.backlog.isEmpty() && watch.missing.isEmpty(),
					"tower complete: backlog=" + village.backlog.size() + " " + watch.report());
				context.assertTrue(watch.jumps == 0 && watch.remotePlacements == 0, watch.report());
				context.assertTrue(village.scaffolding.isEmpty(), "scaffolding removed: " + village.scaffolding.size());
				System.out.println("BUILDER-BEHAVIOUR tower " + watch.report());
				builders.forEach(Entity::discard);
				player.discard();
				fixture.forget();
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 20000)
	public void realHouseIsBuiltOnlyByBuilders(GameTestHelper context) {
		buildReal(context, OFFSET_REAL, 9167, "civilizations:house/level_1", 2);
	}

	@GameTest(setupTicks = 0, maxTicks = 20000)
	public void realSecondHouseIsBuiltOnlyByBuilders(GameTestHelper context) {
		buildReal(context, OFFSET_REAL + 200, 9168, "civilizations:house/level_1_c", 2);
	}

	@GameTest(setupTicks = 0, maxTicks = 40000)
	public void realTownHallIsBuiltOnlyByBuilders(GameTestHelper context) {
		buildReal(context, OFFSET_REAL + 400, 9169, "civilizations:town_hall/level_1", 3);
	}

	@GameTest(setupTicks = 0, maxTicks = 40000)
	public void realWarehouseIsBuiltOnlyByBuilders(GameTestHelper context) {
		buildReal(context, OFFSET_REAL + 600, 9170, "civilizations:warehouse/level_1", 3);
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void aPathDoesNotGoThroughTheLeafOfAnOpenDoor(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_DOOR);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9171);
			BlockPos door = fixture.at(MIDDLE, 0, MIDDLE);
			BlockState open = Blocks.BIRCH_DOOR.defaultBlockState()
				.setValue(DoorBlock.FACING, Direction.SOUTH)
				.setValue(DoorBlock.OPEN, true);
			fixture.level.setBlock(door, open, Block.UPDATE_CLIENTS);
			fixture.level.setBlock(door.above(), open.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
				Block.UPDATE_CLIENTS);
			CitizenEntity body = builder(fixture, village, door);
			body.setOnGround(true);
			for (Direction side : List.of(Direction.EAST, Direction.WEST)) {
				Path path = StandFinder.pathTo(body, door.relative(side, 3)).orElseThrow();
				context.assertTrue(path.getNode(1).x == door.getX(),
					"path to the " + side + " leaves the doorway along the door: " + path.getNode(1));
			}
			body.discard();
			fixture.forget();
			context.succeed();
		});
	}

	private static void layGroundBelowTheFloor(Fixture fixture) {
		for (int x = Fixture.FLOOR_MIN; x <= Fixture.FLOOR_MAX; x++) {
			for (int z = Fixture.FLOOR_MIN; z <= Fixture.FLOOR_MAX; z++) {
				fixture.level.setBlock(fixture.at(x, -2, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}

	static void buildReal(GameTestHelper context, int offset, int villageId, String id, int count) {
		Fixture fixture = Fixture.fenced(context, offset);
		layGroundBelowTheFloor(fixture);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(villageId);
			ServerPlayer player = fixture.player();
			Template template = fixture.civ.templates().get(id, 0).orElseThrow();
			int minX = template.footprint().stream().mapToInt(Pos::x).min().orElseThrow();
			int minZ = template.footprint().stream().mapToInt(Pos::z).min().orElseThrow();
			BlockPos origin = fixture.at(MIN - minX, -1, MIN - minZ);
			Map<Pos, String> blocks = new HashMap<>();
			template.blocks().forEach((pos, block) -> blocks.put(shift(pos, origin), block));
			Set<Pos> footprint = new HashSet<>();
			template.footprint().forEach(pos -> footprint.add(shift(pos, origin)));
			village.buildings.add(new Building(village.newId(), id, 1, Positions.toPos(origin), 0, footprint, 1, 0));
			village.backlog.addAll(ConstructionPlanner.planNew(blocks, footprint, 0,
				fixture.floorY, Set.of(), new WorldTerrain(fixture.level)));
			Set<Pos> expected = new HashSet<>();
			blocks.forEach((pos, block) -> {
				if (!block.startsWith(ConstructionPlanner.AIR)
						&& fixture.level.getBlockState(Positions.toBlockPos(pos)).isAir()) {
					expected.add(pos);
				}
			});
			List<CitizenEntity> builders = new ArrayList<>();
			for (int i = 0; i < count; i++) {
				builders.add(builder(fixture, village, fixture.at(4, 0, 8 + i)));
			}
			Watch watch = new Watch(fixture, builders, expected);
			boolean[] reported = {false};
			context.succeedWhen(() -> {
				watch.tick();
				context.assertTrue(village.backlog.isEmpty() && watch.missing.isEmpty(),
					id + " complete: backlog=" + village.backlog.size() + " " + watch.report());
				if (!reported[0]) {
					reported[0] = true;
					System.out.println("BUILDER-BEHAVIOUR " + id + " blocks=" + expected.size() + " " + watch.report());
				}
				context.assertTrue(watch.jumps == 0 && watch.remotePlacements == 0, watch.report());
				context.assertTrue(village.scaffolding.isEmpty(), "scaffolding removed: " + village.scaffolding.size());
				builders.forEach(Entity::discard);
				player.discard();
				fixture.forget();
			});
		});
	}

	private static Pos shift(Pos pos, BlockPos origin) {
		return new Pos(pos.x() + origin.getX(), pos.y() + origin.getY(), pos.z() + origin.getZ());
	}

	@GameTest(setupTicks = 0, maxTicks = 1500)
	public void workContinuesWhenABuilderDies(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_DEATH);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9163);
			ServerPlayer player = fixture.player();
			CitizenEntity victim = builder(fixture, village, fixture.at(6, 0, 8));
			CitizenEntity other = builder(fixture, village, fixture.at(6, 0, 20));
			village.backlog.add(stone(fixture, 20, 0, 8));
			village.backlog.add(stone(fixture, 20, 0, 20));
			context.runAfterDelay(10, () -> {
				context.assertTrue(victim.task().isPresent(), "the victim has a task");
				victim.kill(fixture.level);
				context.succeedWhen(() -> {
					context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
					other.discard();
					player.discard();
					fixture.forget();
				});
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 1000)
	public void aBuilderDropsWorkThatIsNoLongerWanted(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_DROPPED);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9164);
			ServerPlayer player = fixture.player();
			CitizenEntity body = builder(fixture, village, fixture.at(6, 0, 8));
			WorkItem cancelled = stone(fixture, 24, 0, 8);
			WorkItem kept = stone(fixture, 6, 0, 24);
			village.backlog.add(cancelled);
			context.runAfterDelay(10, () -> {
				context.assertTrue(body.task().isPresent(), "the builder has a task");
				village.backlog.clear();
				village.backlog.add(kept);
				context.succeedWhen(() -> {
					context.assertTrue(village.backlog.isEmpty(), "backlog applied: " + village.backlog.size());
					context.assertTrue(fixture.level.getBlockState(Positions.toBlockPos(cancelled.pos())).isAir(),
						"the cancelled block is not placed");
					body.discard();
					player.discard();
					fixture.forget();
				});
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 6000)
	public void anUnreachableBlockDoesNotStopTheOthers(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_UNREACHABLE);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9165);
			ServerPlayer player = fixture.player();
			CitizenEntity body = builder(fixture, village, fixture.at(6, 0, 8));
			for (int x = 14; x <= 26; x++) {
				for (int z = 14; z <= 26; z++) {
					boolean edge = x == 14 || x == 26 || z == 14 || z == 26;
					for (int y = 0; y < Fixture.AIR_HEIGHT; y++) {
						fixture.level.setBlock(fixture.at(x, y, z), edge ? Blocks.BEDROCK.defaultBlockState()
							: Blocks.LAVA.defaultBlockState(), 2);
					}
				}
			}
			WorkItem unreachable = stone(fixture, 20, 3, 20);
			List<WorkItem> others = List.of(stone(fixture, 6, 0, 12), stone(fixture, 10, 0, 8), stone(fixture, 8, 0, 4));
			village.backlog.add(unreachable);
			village.backlog.addAll(others);
			int[] ticks = {0};
			int[] othersDone = {0};
			context.succeedWhen(() -> {
				ticks[0]++;
				if (othersDone[0] == 0 && village.backlog.stream().noneMatch(others::contains)) {
					othersDone[0] = ticks[0];
				}
				context.assertTrue(othersDone[0] > 0, "the other blocks are placed");
				context.assertTrue(othersDone[0] < 600, "the other blocks waited " + othersDone[0] + " ticks");
				context.assertTrue(village.backlog.isEmpty(), "the last resort places the block");
				System.out.println("BUILDER-BEHAVIOUR unreachable othersDone=" + othersDone[0] + " all=" + ticks[0]);
				body.discard();
				player.discard();
				fixture.forget();
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 1500)
	public void workContinuesWhenThePlayerReturns(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_RETURN);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9166);
			ServerPlayer player = fixture.player();
			Vec3 near = player.position();
			CitizenEntity body = builder(fixture, village, fixture.at(6, 0, 8));
			context.runAfterDelay(10, () -> {
				player.setPos(near.add(5000, 0, 0));
				context.runAfterDelay(5, () -> {
					player.setPos(near);
					village.backlog.add(stone(fixture, 20, 0, 8));
					Watch watch = new Watch(fixture, List.of(body), Set.of(Positions.toPos(fixture.at(20, 0, 8))));
					context.succeedWhen(() -> {
						watch.tick();
						context.assertTrue(village.backlog.isEmpty() && watch.missing.isEmpty(), watch.report());
						context.assertTrue(watch.jumps == 0 && watch.remotePlacements == 0, watch.report());
						body.discard();
						player.discard();
						fixture.forget();
					});
				});
			});
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 1200)
	public void builderWalksAroundALongWallWithoutTeleporting(GameTestHelper context) {
		Fixture fixture = Fixture.fenced(context, OFFSET_DETOUR);
		context.runAfterDelay(CHUNK_SETTLE_TICKS, () -> {
			Village village = fixture.ruled(9161);
			ServerPlayer player = fixture.player();
			for (int x = Fixture.FLOOR_MIN; x <= 16; x++) {
				for (int y = 0; y <= 3; y++) {
					fixture.level.setBlock(fixture.at(x, y, 9), Blocks.STONE.defaultBlockState(), 2);
				}
			}
			CitizenEntity body = builder(fixture, village, fixture.at(6, 0, 6));
			Pos target = Positions.toPos(fixture.at(6, 0, 15));
			village.backlog.add(new WorkItem(WorkKind.PLACE, target, STONE, 1));
			Watch watch = new Watch(fixture, List.of(body), Set.of(target));
			context.succeedWhen(() -> {
				watch.tick();
				context.assertTrue(village.backlog.isEmpty() && watch.missing.isEmpty(), "placed: " + watch.report()
					+ " body=" + body.blockPosition().subtract(fixture.base));
				context.assertTrue(watch.jumps == 0 && watch.remotePlacements == 0, watch.report());
				System.out.println("BUILDER-BEHAVIOUR detour " + watch.report());
				body.discard();
				player.discard();
				fixture.forget();
			});
		});
	}
}
