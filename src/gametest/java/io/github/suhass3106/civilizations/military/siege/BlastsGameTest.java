package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.siege.Repairs;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BlastsGameTest {
	private static final Blast STRONG = new Blast(4, 5, 40);
	private static final Blast STEERED = new Blast(6, 5, 100);
	private static final int MIDDLE = 3;
	private static final int MOST_SHOTS = 10;
	private static final int MANY = 10;
	private static final int SALVOS = 60;
	private static final long MOST_NANOS = 2_000_000;

	private static void blast(SiegeSite site, Vec3 place) {
		Blasts.explode(site.level, place, STRONG, site.shooter);
		Blasts.tick();
	}

	private static Vec3 middle(SiegeSite site) {
		return Vec3.atCenterOf(site.base.above(MIDDLE));
	}

	@GameTest
	public void blastBreaksAtMost40BlocksIn3BlocksRadius(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7000, 9921);
		site.declareWar();
		site.cube(Blocks.STONE);
		blast(site, middle(site));
		context.assertValueEqual(site.missingFromCube(), (long) Blasts.MOST_BLOCKS, "broken blocks");
		boolean isFar = BlockPos.betweenClosedStream(site.base.offset(-6, 0, -6), site.base.offset(6, 6, 6))
			.filter(pos -> site.level.getBlockState(pos).isAir())
			.anyMatch(pos -> Vec3.atCenterOf(pos).distanceTo(middle(site)) > Blasts.LARGEST_RADIUS);
		context.assertFalse(isFar, "a block outside the radius broke");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void peaceRuleProtectsTowns(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7100, 9923);
		site.cube(Blocks.STONE);
		inPeace(false, () -> blast(site, middle(site)));
		context.assertValueEqual(site.missingFromCube(), 0L, "broken blocks");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void soldiersBreakNothingInPeace(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8000, 9939);
		site.cube(Blocks.STONE);
		Blasts.explode(site.level, middle(site), STRONG, site.town.id);
		Blasts.tick();
		context.assertValueEqual(site.missingFromCube(), 0L, "broken blocks");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void aTankShotBreaksAHouseInPeace(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8100, 9941);
		context.assertValueEqual(shotsUntilABlockBreaks(site, "civilizations:house"), 1, "shots for a house");
		context.succeed();
	}

	@GameTest
	public void aTankShotBreaksTheOwnTown(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8200, 9943);
		site.ruleTheTown();
		context.assertValueEqual(shotsUntilABlockBreaks(site, "civilizations:house"), 1, "shots for the own house");
		context.succeed();
	}

	@GameTest
	public void aFortNeedsMoreShotsThanAHouse(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8300, 9945);
		int shots = shotsUntilABlockBreaks(site, "civilizations:star_fort");
		context.assertTrue(shots > 1 && shots < MOST_SHOTS, "shots for a fort: " + shots);
		context.succeed();
	}

	@GameTest
	public void chestsAndTheFlagStay(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8400, 9947);
		site.cube(Blocks.DIRT);
		BlockPos centre = site.base.above(MIDDLE);
		List<Block> strong = List.of(Blocks.CHEST, CivBlocks.SETTLEMENT_FLAG, Blocks.BARREL);
		for (int i = 0; i < strong.size(); i++) {
			site.level.setBlock(centre.offset(i - 1, 0, 0), strong.get(i).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		blast(site, middle(site));
		for (int i = 0; i < strong.size(); i++) {
			context.assertTrue(site.level.getBlockState(centre.offset(i - 1, 0, 0)).is(strong.get(i)), strong.get(i) + " broke");
		}
		context.assertTrue(site.missingFromCube() > 0, "no block broke");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void manyBlastsBreakBlocksInMoreThanOneTick(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8500, 9949);
		site.cube(Blocks.STONE);
		for (int i = 0; i < MANY; i++) {
			Blasts.explode(site.level, middle(site), STRONG, site.shooter);
		}
		long before = 0;
		for (int tick = 0; tick < MANY; tick++) {
			Blasts.tick();
			long now = site.missingFromCube();
			context.assertTrue(now - before <= Blasts.BLOCKS_IN_A_TICK, "broken blocks in a tick: " + (now - before));
			before = now;
		}
		context.assertTrue(before > Blasts.BLOCKS_IN_A_TICK, "a request is lost: " + before);
		site.clear();
		context.succeed();
	}

	private static int shotsUntilABlockBreaks(SiegeSite site, String building) {
		Structure structure = site.register(building);
		site.place(structure);
		long before = site.missing(structure);
		Blast shot = CivilizationsMod.MILITARY.catalog().weapon("civilizations:tank_gun").orElseThrow().blast().orElseThrow();
		Vec3 place = structure.blocks().entrySet().stream()
			.filter(entry -> Structures.mayFall(entry.getValue()) && isAFullBlock(site, Positions.toBlockPos(entry.getKey())))
			.min(Map.Entry.comparingByKey(Comparator.comparingInt(Pos::y).thenComparingInt(Pos::x).thenComparingInt(Pos::z)))
			.map(entry -> Vec3.atCenterOf(Positions.toBlockPos(entry.getKey()))).orElseThrow();
		int shots = 0;
		while (site.missing(structure) == before && shots < MOST_SHOTS) {
			Blasts.explode(site.level, place, shot, site.shooter);
			Blasts.tick();
			shots++;
		}
		return shots;
	}

	private static boolean isAFullBlock(SiegeSite site, BlockPos pos) {
		return site.level.getBlockState(pos).isCollisionShapeFullBlock(site.level, pos);
	}

	@GameTest
	public void containerAndBedNeverBreak(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7200, 9925);
		site.declareWar();
		for (Block block : new Block[] {Blocks.CHEST, Blocks.BEDROCK, Blocks.OBSIDIAN}) {
			site.cube(block);
			blast(site, middle(site));
			context.assertValueEqual(site.missingFromCube(), 0L, "broken blocks of " + block);
		}
		site.clear();
		context.assertFalse(Structures.mayFall("minecraft:white_bed[facing=north,occupied=false,part=foot]"), "a bed falls");
		context.succeed();
	}

	@GameTest
	public void settingOffProtectsPlayerBuildings(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7300, 9927);
		site.declareWar();
		site.cube(Blocks.STONE);
		withoutOtherBlocks(() -> blast(site, middle(site)));
		context.assertValueEqual(site.missingFromCube(), 0L, "broken blocks");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void settingOffStillBreaksRegisteredBuildings(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7400, 9929);
		site.declareWar();
		Structure house = site.registerHouse();
		site.place(house);
		long before = site.missing(house);
		Vec3 wall = house.blocks().entrySet().stream().filter(entry -> Structures.mayFall(entry.getValue()))
			.map(entry -> Vec3.atCenterOf(Positions.toBlockPos(entry.getKey()))).findFirst().orElseThrow();
		withoutOtherBlocks(() -> blast(site, wall));
		context.assertTrue(site.missing(house) > before, "the house lost blocks");
		Optional<StructureDamage> damage = site.damage(house);
		context.assertTrue(damage.filter(d -> d.lost() > 0).isPresent(), "the house lost health");
		context.succeed();
	}

	@GameTest
	public void farDamageShowsWhenTheChunkLoads(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7600, 9931);
		Structure house = site.registerHouse();
		house.damage(site.civ.state(), Double.MAX_VALUE);
		Ruins.showAll(site.level.getServer());
		context.assertValueEqual(site.damage(house).orElseThrow().shown(), Stage.WHOLE, "shown before the chunk loads");
		site.place(house);
		long before = site.missing(house);
		Ruins.showAll(site.level.getServer());
		context.assertValueEqual(site.damage(house).orElseThrow().shown(), Stage.RUIN, "shown after the chunk loads");
		context.assertTrue(site.missing(house) > before, "blocks fell");
		context.succeed();
	}

	@GameTest
	public void repairedRuinGoesToTheBuilders(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7700, 9933);
		Structure house = site.registerHouse();
		site.place(house);
		house.damage(site.civ.state(), Double.MAX_VALUE);
		Ruins.showAll(site.level.getServer());
		long missing = site.missing(house);
		Ruins.showAll(site.level.getServer());
		context.assertTrue(site.town.backlog.isEmpty(), "the builders work without a payment");
		context.assertValueEqual(Repairs.start(site.civ.state(), site.town, house.id(), List.of()),
			Repairs.Result.STARTED, "start of the repair");
		Ruins.showAll(site.level.getServer());
		context.assertValueEqual((long) site.town.backlog.size(), missing, "work for the builders");
		context.assertTrue(site.damage(house).isPresent(), "the damage is forgotten too early");
		site.town.backlog.clear();
		site.place(house);
		Ruins.showAll(site.level.getServer());
		context.assertTrue(site.damage(house).isEmpty(), "the damage is forgotten");
		context.succeed();
	}

	@GameTest
	public void twoBlastsInOneTickAtMost(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7800, 9935);
		site.declareWar();
		site.cube(Blocks.STONE);
		for (int side : new int[] {-4, 0, 4}) {
			Blasts.explode(site.level, middle(site).add(side, 0, 0), STRONG, site.shooter);
		}
		Blasts.tick();
		context.assertValueEqual(site.missingFromCube(), 2L * Blasts.MOST_BLOCKS, "broken blocks after one tick");
		Blasts.tick();
		context.assertValueEqual(site.missingFromCube(), 3L * Blasts.MOST_BLOCKS, "broken blocks after two ticks");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void aSteeredMissileUsesTheWholeTick(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 8600, 9951);
		site.declareWar();
		site.cube(Blocks.DIRT);
		Blasts.explode(site.level, middle(site).add(-2, 0, 0), STEERED, site.shooter);
		Blasts.explode(site.level, middle(site).add(4, 0, 0), STRONG, site.shooter);
		Blasts.tick();
		context.assertValueEqual(site.missingFromCube(), (long) Blasts.MAX_WEAPON_BLOCKS, "broken blocks after one tick");
		Blasts.tick();
		context.assertTrue(site.missingFromCube() > Blasts.MAX_WEAPON_BLOCKS, "the second blast is lost");
		site.clear();
		context.succeed();
	}

	@GameTest
	public void salvoStaysInTheBlastBudget(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7900, 9937);
		site.declareWar();
		WeaponType salvo = CivilizationsMod.MILITARY.catalog().weapon("civilizations:rocket_salvo").orElseThrow();
		List<Long> times = new ArrayList<>();
		for (int shot = 0; shot < SALVOS; shot++) {
			site.cube(Blocks.STONE);
			for (int rocket = 0; rocket < salvo.aim().salvo(); rocket++) {
				Blasts.explode(site.level, middle(site).add(rocket - 2.5, 0, 0), salvo.blast().orElseThrow(), site.shooter);
			}
			for (int tick = 0; tick < salvo.aim().salvo() / Blasts.BLASTS_IN_A_TICK; tick++) {
				long start = System.nanoTime();
				Blasts.tick();
				if (shot >= SALVOS / 2) {
					times.add(System.nanoTime() - start);
				}
			}
		}
		site.clear();
		times.sort(null);
		long slow = times.get(times.size() * 95 / 100);
		context.assertTrue(slow <= MOST_NANOS, "the blasts of a salvo need " + slow / 1000 + " microseconds in a tick");
		context.succeed();
	}

	private static void inPeace(boolean mayBreak, Runnable action) {
		boolean before = CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace();
		CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace(mayBreak);
		try {
			action.run();
		} finally {
			CivilizationsMod.CONFIG.vehiclesBreakBlocksInPeace(before);
		}
	}

	private static void withoutOtherBlocks(Runnable action) {
		boolean before = CivilizationsMod.CONFIG.siegeBreaksOtherBlocks();
		CivilizationsMod.CONFIG.siegeBreaksOtherBlocks(false);
		try {
			action.run();
		} finally {
			CivilizationsMod.CONFIG.siegeBreaksOtherBlocks(before);
		}
	}
}
