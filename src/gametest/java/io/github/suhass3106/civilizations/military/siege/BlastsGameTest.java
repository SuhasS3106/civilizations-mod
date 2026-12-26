package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.military.siege.Stage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureDamage;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class BlastsGameTest {
	private static final Blast STRONG = new Blast(4, 5, 100);
	private static final int MIDDLE = 3;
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
	public void blastBreaksAtMost12BlocksIn2BlocksRadius(GameTestHelper context) {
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
	public void noBlockBreaksWithoutAWar(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 7100, 9923);
		site.cube(Blocks.STONE);
		blast(site, middle(site));
		context.assertValueEqual(site.missingFromCube(), 0L, "broken blocks");
		site.clear();
		context.succeed();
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
		StructureDamage ruin = site.damage(house).orElseThrow();
		StructureHealth.show(site.civ.state(), new StructureDamage(ruin.id(), ruin.full(), 0, Stage.RUIN,
			ruin.stopped()), Stage.RUIN);
		Ruins.showAll(site.level.getServer());
		context.assertValueEqual((long) site.town.backlog.size(), missing, "work for the builders");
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
