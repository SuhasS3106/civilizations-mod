package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionPlanner;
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
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BuilderBehaviourGameTest {
	private static final int OFFSET_HOUSE = 4400;
	private static final int OFFSET_DETOUR = 4600;
	private static final int CHUNK_SETTLE_TICKS = 20;
	private static final int MIN = 8;
	private static final int MAX = 18;
	private static final int MIDDLE = 13;
	private static final int ROOF = 5;
	private static final String STONE = "minecraft:stone";

	private static final class Watch {
		private static final double MAX_STEP = 1.5;
		private static final double MAX_ARM = 5.1;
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
				longestStill = Math.max(longestStill, stillFor);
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
				+ " ticks=" + ticks + " walked=" + Math.round(walked) + " missing=" + missing.size();
		}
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
		Fixture fixture = new Fixture(context, OFFSET_HOUSE);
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

	@GameTest(setupTicks = 0, maxTicks = 1200)
	public void builderWalksAroundALongWallWithoutTeleporting(GameTestHelper context) {
		Fixture fixture = new Fixture(context, OFFSET_DETOUR);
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
