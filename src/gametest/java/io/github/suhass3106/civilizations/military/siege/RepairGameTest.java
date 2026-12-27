package io.github.suhass3106.civilizations.military.siege;

import io.github.suhass3106.civilizations.construction.WorldExecutor;
import io.github.suhass3106.civilizations.military.siege.DamageSurvey.Row;
import io.github.suhass3106.civilizations.military.siege.Structures.Structure;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.siege.Repairs.Result;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public final class RepairGameTest {
	private static final int BROKEN = 10;
	private static final int MOST_ROUNDS = 200;

	private static Structure damagedHouse(SiegeSite site) {
		Structure house = site.registerHouse();
		site.place(house);
		List<Pos> high = house.blocks().entrySet().stream().filter(entry -> Structures.mayFall(entry.getValue()))
			.filter(entry -> !site.level.getBlockState(Positions.toBlockPos(entry.getKey())).isAir())
			.map(Map.Entry::getKey)
			.sorted(Comparator.comparingInt(Pos::y).reversed().thenComparingInt(Pos::x).thenComparingInt(Pos::z))
			.limit(BROKEN).toList();
		high.forEach(pos -> site.level.setBlock(Positions.toBlockPos(pos), Blocks.AIR.defaultBlockState(),
			Block.UPDATE_CLIENTS));
		house.damage(site.civ.state(), 1);
		return house;
	}

	private static Row row(SiegeSite site) {
		return DamageSurvey.of(site.level, site.civ.state(), site.town).getFirst();
	}

	@GameTest
	public void buildersPutTheBlocksBackFromTheBottom(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9500, 9963);
		Structure house = damagedHouse(site);
		site.town.treasury.deposit(1000);
		site.town.stockpile.add(Goods.WOOD, 100);
		long missing = site.missing(house);
		context.assertTrue(missing >= BROKEN, "missing blocks: " + missing);
		context.assertValueEqual(RepairWork.start(site.civ.state(), site.town, row(site)), Result.STARTED, "start");
		Ruins.showAll(site.level.getServer());
		List<Integer> heights = site.town.backlog.stream().map(item -> item.pos().y()).toList();
		context.assertValueEqual(heights, heights.stream().sorted().toList(), "order of the work");
		for (int i = 0; i < MOST_ROUNDS && !site.town.backlog.isEmpty(); i++) {
			WorldExecutor.tick(site.level.getServer());
		}
		Ruins.showAll(site.level.getServer());
		context.assertValueEqual(site.missing(house), 0L, "missing blocks after the repair");
		context.assertTrue(site.damage(house).isEmpty(), "the house is still in the list");
		context.succeed();
	}

	@GameTest
	public void thePriceFollowsTheMissingBlocks(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9600, 9965);
		Structure house = damagedHouse(site);
		long all = house.blocks().values().stream().filter(Structures::mayFall).count();
		double share = row(site).share();
		context.assertTrue(Math.abs(share - (double) site.missing(house) / all) < 0.001, "share of the damage: " + share);
		context.succeed();
	}

	@GameTest
	public void aReplacedBlockIsNotMissing(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9700, 9967);
		Structure house = damagedHouse(site);
		double before = row(site).share();
		house.blocks().keySet().stream().map(Positions::toBlockPos)
			.filter(pos -> !site.level.getBlockState(pos).isAir()).limit(20)
			.forEach(pos -> site.level.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
		context.assertValueEqual(row(site).share(), before, "share of the damage");
		context.succeed();
	}

	@GameTest
	public void aKingPaysForARepair(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9800, 9969);
		Structure house = damagedHouse(site);
		site.town.treasury.withdraw(site.town.treasury.balance());
		RepairWork.kingRepairs(site.level, site.civ, site.town);
		context.assertFalse(site.damage(house).orElseThrow().repairing(), "a poor king repairs");
		site.town.treasury.deposit(1000);
		site.town.stockpile.add(Goods.WOOD, 100);
		RepairWork.kingRepairs(site.level, site.civ, site.town);
		context.assertTrue(site.damage(house).orElseThrow().repairing(), "the king does not repair");
		context.assertTrue(site.town.treasury.balance() < 1000, "the king did not pay");
		context.succeed();
	}

	@GameTest
	public void aPlayerDecidesAboutTheRepair(GameTestHelper context) {
		SiegeSite site = new SiegeSite(context, 9900, 9971);
		Structure house = damagedHouse(site);
		site.ruleTheTown();
		site.town.treasury.deposit(1000);
		site.town.stockpile.add(Goods.WOOD, 100);
		RepairWork.kingRepairs(site.level, site.civ, site.town);
		context.assertFalse(site.damage(house).orElseThrow().repairing(), "the town of a player repairs without an order");
		context.succeed();
	}
}
