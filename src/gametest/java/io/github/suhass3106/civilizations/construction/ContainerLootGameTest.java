package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.village.ReputationListeners;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class ContainerLootGameTest {
	private static final int REMOTE = 400;
	private static final int LEVELS_WITH_STORAGE = 70;
	private static final int HOUSE_ID = 1;
	private static final int ROLLS = 1000;
	private static final int MOST_STACKS = 8;
	private static final int PRICE_OF_A_STACK = 5;
	private static final String HOUSE_MODEL = "civilizations:house/level_1";

	private record House(Fixture fixture, Building building, List<BlockPos> containers) {
		Village village() {
			return fixture.village;
		}

		RandomizableContainer container(int index) {
			return (RandomizableContainer) fixture.level.getBlockEntity(containers.get(index));
		}

		void stock() {
			ContainerLoot.stock(fixture.level, fixture.civ, village());
		}
	}

	private static House house(GameTestHelper context, int villageId) {
		Fixture fixture = new Fixture(context, REMOTE);
		Village village = fixture.ruled(villageId);
		Template template = fixture.civ.templates().get(HOUSE_MODEL, 0).orElseThrow();
		Pos origin = Positions.toPos(fixture.at(10, 0, 10));
		Building building = new Building(HOUSE_ID, Building.HOUSE, 1, origin, 0, template.at(origin).footprint(), 2, 0,
			HOUSE_MODEL);
		village.buildings.add(building);
		Map<Pos, String> blocks = template.at(origin).blocks();
		List<BlockPos> containers = ContainerLoot.places(blocks).map(Positions::toBlockPos).toList();
		containers.forEach(pos -> fixture.level.setBlock(pos,
			BlockStrings.parse(blocks.get(Positions.toPos(pos))).orElseThrow(), 2));
		context.assertValueEqual(containers.size(), 2, "containers of the house");
		return new House(fixture, building, containers);
	}

	private static void assertReputation(GameTestHelper context, House house, ServerPlayer player, int expected) {
		context.assertValueEqual(house.fixture().kingdom.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0),
			expected, "reputation of the player");
	}

	private static void breakWithTwoStacks(House house, ServerPlayer player) {
		house.container(0).setItem(3, new ItemStack(Items.BREAD, 2));
		house.container(0).setItem(9, new ItemStack(Items.BREAD, 5));
		house.container(0).setItem(14, new ItemStack(Items.IRON_INGOT));
		player.gameMode.destroyBlock(house.containers().get(0));
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void aCompletedBuildingGetsLootOneTime(GameTestHelper context) {
		House house = house(context, 9301);
		Village village = house.village();
		village.unstocked.add(HOUSE_ID);
		WorkItem last = new WorkItem(WorkKind.PLACE, Positions.toPos(house.containers().get(1)), "minecraft:barrel", 1);
		village.backlog.add(last);
		house.stock();
		context.assertTrue(house.container(0).getLootTable() == null, "no loot before the last block");
		village.backlog.clear();
		house.stock();
		for (int i = 0; i < house.containers().size(); i++) {
			context.assertValueEqual(house.container(i).getLootTable(), ContainerLoot.table(HOUSE_MODEL).orElseThrow(),
				"loot of the house");
			context.assertTrue(!house.container(i).isEmpty(), "the container has items");
			house.container(i).clearContent();
		}
		house.stock();
		context.assertTrue(house.container(0).isEmpty() && house.container(1).isEmpty(), "no second loot");
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void anUpgradeFillsOnlyEmptyContainers(GameTestHelper context) {
		House house = house(context, 9302);
		house.container(0).setItem(0, new ItemStack(Items.DIAMOND, 3));
		house.village().unstocked.add(HOUSE_ID);
		house.stock();
		context.assertTrue(house.container(0).getLootTable() == null, "the full container has no new loot");
		context.assertValueEqual(house.container(0).countItem(Items.DIAMOND), 3, "diamonds");
		context.assertTrue(house.container(1).getLootTable() != null, "the empty container has loot");
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void aRepairedContainerIsEmpty(GameTestHelper context) {
		House house = house(context, 9303);
		BlockPos pos = house.containers().get(0);
		String block = BlockStrings.of(house.fixture().level.getBlockState(pos));
		house.fixture().level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
		BlockApplier.apply(house.fixture().level, Optional.of(house.village()),
			new WorkItem(WorkKind.PLACE, Positions.toPos(pos), block, 1), false);
		house.stock();
		context.assertTrue(house.container(0).getLootTable() == null && house.container(0).isEmpty(), "no loot");
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void aStrangerPaysForEachStack(GameTestHelper context) {
		House house = house(context, 9304);
		ServerPlayer player = house.fixture().player();
		breakWithTwoStacks(house, player);
		assertReputation(context, house, player, -2 * PRICE_OF_A_STACK);
		player.gameMode.destroyBlock(house.containers().get(1));
		assertReputation(context, house, player, -2 * PRICE_OF_A_STACK - 1);
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void lootThatNobodyOpenedAlsoCosts(GameTestHelper context) {
		House house = house(context, 9305);
		ServerPlayer player = house.fixture().player();
		house.village().unstocked.add(HOUSE_ID);
		house.stock();
		player.gameMode.destroyBlock(house.containers().get(0));
		int reputation = house.fixture().kingdom.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0);
		context.assertTrue(reputation <= -PRICE_OF_A_STACK && reputation >= -PRICE_OF_A_STACK * MOST_STACKS
			&& reputation % PRICE_OF_A_STACK == 0, "price of the loot: " + reputation);
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void aChestOfAPlayerCostsOneBlock(GameTestHelper context) {
		House house = house(context, 9306);
		ServerPlayer player = house.fixture().player();
		BlockPos own = Positions.toBlockPos(house.building().origin()).above(9);
		house.fixture().level.setBlock(own, Blocks.CHEST.defaultBlockState(), 2);
		RandomizableContainer chest = (RandomizableContainer) house.fixture().level.getBlockEntity(own);
		chest.setItem(0, new ItemStack(Items.DIAMOND));
		chest.setItem(1, new ItemStack(Items.BREAD));
		player.gameMode.destroyBlock(own);
		assertReputation(context, house, player, -1);
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void aMemberPaysNothing(GameTestHelper context) {
		House house = house(context, 9307);
		ServerPlayer player = house.fixture().player();
		house.fixture().kingdom.rulers.add(new PlayerRef(player.getUUID()));
		breakWithTwoStacks(house, player);
		assertReputation(context, house, player, 0);
		context.succeed();
	}

	private static Kingdom foreignKingdom(GameTestHelper context, House house, ServerPlayer player, int villageId) {
		Village home = new Village(villageId, "Home " + villageId, new Pos(0, 64, 0), villageId);
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(house.fixture().civ.state(), home));
		return TestKingdoms.ruled(house.fixture().civ.state(), home, new PlayerRef(player.getUUID()));
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void anAllyPaysForEachStack(GameTestHelper context) {
		House house = house(context, 9308);
		ServerPlayer player = house.fixture().player();
		Kingdom owner = house.fixture().kingdom;
		Kingdom own = foreignKingdom(context, house, player, 9408);
		own.relations.put(owner.id, Relations.LIMIT);
		owner.relations.put(own.id, Relations.LIMIT);
		context.assertValueEqual(Relations.state(owner, own), RelationState.ALLIANCE, "relation");
		breakWithTwoStacks(house, player);
		assertReputation(context, house, player, -2 * PRICE_OF_A_STACK);
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void anEnemyInAWarPaysNothing(GameTestHelper context) {
		House house = house(context, 9309);
		ServerPlayer player = house.fixture().player();
		Kingdom owner = house.fixture().kingdom;
		Kingdom own = foreignKingdom(context, house, player, 9409);
		Wars.declare(house.fixture().civ.state(), own, owner, "test", house.fixture().civ.state().lastTick);
		try {
			breakWithTwoStacks(house, player);
			ReputationListeners.record(house.fixture().level, player, house.containers().get(1),
				ReputationEvent.TAKE_FROM_CONTAINER);
			assertReputation(context, house, player, 0);
			context.succeed();
		} finally {
			house.fixture().civ.state().military.wars.clear();
		}
	}

	private static Map<String, Double> pricesOfTheGunsmith() {
		Map<String, Double> prices = new HashMap<>();
		CivilizationsMod.GUNS.shop().offers().stream().filter(offer -> offer.kind() != GunsmithOffer.Kind.ORDER)
			.forEach(offer -> prices.put(offer.item(), (double) offer.price() / offer.count()));
		return prices;
	}

	private static double crownsOf(LevelDefinition level) {
		return level.cost().stream().filter(CoinsCost.class::isInstance).mapToLong(cost -> ((CoinsCost) cost).amount()).sum();
	}

	private static void checkValue(GameTestHelper context, BuildingDefinition definition, LevelDefinition level,
			Template template, LootTable table, Map<String, Double> prices) {
		double containers = ContainerLoot.places(template.blocks()).count();
		double crowns = 0;
		double goods = 0;
		LootParams params = new LootParams.Builder(context.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
			.create(LootContextParamSets.CHEST);
		for (int i = 0; i < ROLLS; i++) {
			SimpleContainer container = new SimpleContainer(27);
			List<ItemStack> loot = table.getRandomItems(params);
			loot.forEach(stack -> container.addItem(stack.copy()));
			int stacks = SmashedContainers.stacks(container);
			context.assertTrue(stacks >= 1 && stacks <= MOST_STACKS, template.id() + " gives stacks: " + stacks);
			for (ItemStack stack : loot) {
				crowns += stack.is(CivItems.CROWN) ? stack.getCount() : 0;
				goods += prices.getOrDefault(GunParts.id(stack.getItem()), 0.0) * stack.getCount();
			}
		}
		double cost = crownsOf(level);
		double averageCrowns = crowns / ROLLS * containers;
		double averageValue = goods / ROLLS * containers + averageCrowns;
		context.assertTrue(averageCrowns <= cost / 4,
			template.id() + " gives crowns: " + averageCrowns + " and costs " + cost);
		context.assertTrue(averageValue < cost,
			definition.id() + " " + template.id() + " gives goods: " + averageValue + " and costs " + cost);
	}

	@GameTest(setupTicks = 0, maxTicks = 200)
	public void eachListGivesItemsWithinTheLimits(GameTestHelper context) {
		Fixture fixture = new Fixture(context, REMOTE);
		Map<String, Double> prices = pricesOfTheGunsmith();
		context.assertTrue(!prices.isEmpty(), "prices of the gunsmith");
		int checked = 0;
		for (BuildingDefinition definition : fixture.civ.definitions().all()) {
			for (LevelDefinition level : definition.levels()) {
				for (String id : level.templates()) {
					Optional<Template> template = fixture.civ.templates().get(id, 0)
						.filter(each -> ContainerLoot.places(each.blocks()).findAny().isPresent());
					if (template.isPresent()) {
						LootTable table = fixture.level.getServer().reloadableRegistries()
							.getLootTable(ContainerLoot.table(id).orElseThrow());
						context.assertTrue(table != LootTable.EMPTY, "no loot list for " + id);
						checkValue(context, definition, level, template.get(), table, prices);
						checked++;
					}
				}
			}
		}
		context.assertTrue(checked >= LEVELS_WITH_STORAGE, "levels with loot: " + checked);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aGunFromTheLootIsAUsualGun(GameTestHelper context) {
		for (String id : List.of("civilizations:musket", "civilizations:pistol")) {
			context.assertValueEqual(GunItem.stats(GunParts.item(id)), GunItem.stats(GunParts.gun(GunBuild.plain(id))),
				"numbers of " + id);
			context.assertTrue(GunItem.stats(GunParts.item(id)).isPresent(), id + " can fire");
		}
		context.succeed();
	}
}
