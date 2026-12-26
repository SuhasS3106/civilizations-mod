package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Citizen;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CitizenEntityGameTest {
	private static CitizenEntity spawn(GameTestHelper context, int x, int z) {
		ServerLevel level = context.getLevel();
		BlockPos pos = context.absolutePos(new BlockPos(x, 1, z));
		CitizenEntity entity = CivEntities.CITIZEN.spawn(level, pos, EntitySpawnReason.COMMAND);
		entity.setPersistenceRequired();
		return entity;
	}

	private static Villager librarian(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Villager villager = EntityTypes.VILLAGER.spawn(level, context.absolutePos(new BlockPos(4, 1, 4)),
			EntitySpawnReason.COMMAND);
		villager.setVillagerData(villager.getVillagerData()
			.withProfession(level.registryAccess(), VillagerProfession.LIBRARIAN).withLevel(2));
		villager.setVillagerXp(15);
		villager.getOffers();
		return villager;
	}

	private static boolean sameOffers(MerchantOffers a, MerchantOffers b) {
		if (a.size() != b.size()) {
			return false;
		}
		for (int i = 0; i < a.size(); i++) {
			MerchantOffer x = a.get(i);
			MerchantOffer y = b.get(i);
			if (!ItemStack.matches(x.getResult(), y.getResult()) || !ItemStack.matches(x.getCostA(), y.getCostA())
				|| !ItemStack.matches(x.getCostB(), y.getCostB()) || x.getMaxUses() != y.getMaxUses()) {
				return false;
			}
		}
		return true;
	}

	private static Citizen record(Job job) {
		Citizen c = new Citizen(1, "Ann", false, false);
		c.job = job;
		return c;
	}

	@GameTest
	public void tradeDataRoundTrips(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Villager villager = librarian(context);
		TradeData original = TradeData.of(villager);
		context.assertTrue(!original.offers().isEmpty(), "the villager has offers");
		TradeData copy = TradeData.decode(original.encode(level.registryAccess()), level.registryAccess())
			.orElseThrow();
		context.assertValueEqual(copy.profession(), original.profession(), "profession");
		context.assertValueEqual(copy.level(), 2, "level");
		context.assertValueEqual(copy.xp(), 15, "xp");
		context.assertTrue(sameOffers(original.offers(), copy.offers()), "offers");
		context.succeed();
	}

	@GameTest
	public void badTradeDataDecodesToEmpty(GameTestHelper context) {
		context.assertTrue(TradeData.decode("{not snbt", context.getLevel().registryAccess()).isEmpty(), "empty");
		context.succeed();
	}

	@GameTest
	public void aBuilderIsQuietWhileItBuilds(GameTestHelper context) {
		CitizenEntity body = spawn(context, 2, 2);
		body.show(record(Job.BUILDER));
		context.assertTrue(body.getAmbientSound() != null, "a builder without work has a voice");
		body.assign(new WorkItem(WorkKind.PLACE, new Pos(0, 0, 0), "minecraft:stone", 1));
		context.assertTrue(body.getAmbientSound() == null, "a builder at work is quiet");
		body.clearTask();
		body.discard();
		context.succeed();
	}

	@GameTest
	public void nonTraderHasNoOffers(GameTestHelper context) {
		CitizenEntity body = spawn(context, 2, 2);
		body.show(record(Job.BUILDER));
		context.assertTrue(body.getVillagerData().profession().is(VillagerProfession.MASON), "mason");
		context.assertTrue(body.getOffers().isEmpty(), "no offers");
		context.succeed();
	}

	@GameTest
	public void armorerSellsArmour(GameTestHelper context) {
		Citizen record = record(Job.TRADER);
		record.profession = "minecraft:armorer";
		CitizenEntity body = spawn(context, 2, 2);
		body.show(record);
		context.assertTrue(body.getVillagerData().profession().is(VillagerProfession.ARMORER), "armorer");
		context.assertValueEqual(body.getVillagerData().level(), 1, "level");
		context.assertTrue(!body.getOffers().isEmpty(), "offers");
		TradeData stored = TradeData.decode(TradeData.of(body).encode(context.getLevel().registryAccess()),
			context.getLevel().registryAccess()).orElseThrow();
		context.assertValueEqual(stored.profession(), "minecraft:armorer", "stored profession");
		context.assertTrue(sameOffers(body.getOffers(), stored.offers()), "stored offers");
		context.succeed();
	}

	@GameTest
	public void offersSurviveJobChange(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Villager villager = librarian(context);
		Citizen record = record(Job.TRADER);
		record.tradeData = TradeData.of(villager).encode(level.registryAccess());
		CitizenEntity body = spawn(context, 2, 2);
		body.show(record);
		context.assertTrue(sameOffers(villager.getOffers(), body.getOffers()), "offers as trader");
		record.job = Job.BUILDER;
		body.show(record);
		context.assertTrue(body.getOffers().isEmpty(), "no offers as builder");
		context.assertTrue(body.getVillagerData().profession().is(VillagerProfession.MASON), "mason");
		record.job = Job.TRADER;
		body.show(record);
		context.assertTrue(sameOffers(villager.getOffers(), body.getOffers()), "offers again");
		context.assertTrue(body.getVillagerData().profession().is(VillagerProfession.LIBRARIAN), "librarian");
		context.succeed();
	}

	@GameTest
	public void bindingSurvivesSaveAndLoad(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		CitizenEntity body = spawn(context, 2, 2);
		body.bind(3, 7);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		body.saveWithoutId(output);
		CitizenEntity loaded = CivEntities.CITIZEN.create(level, EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
		context.assertValueEqual(loaded.villageId(), 3, "village id");
		context.assertValueEqual(loaded.citizenId(), 7, "citizen id");
		context.succeed();
	}

	@GameTest(setupTicks = 0, maxTicks = 1300)
	public void citizensDoNotBreed(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		for (int x = -2; x <= 12; x++) {
			for (int z = -2; z <= 12; z++) {
				level.setBlock(base.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
			}
		}
		Village village = TestVillages.contented(level.getServer(), 9390,
			new Pos(base.getX(), base.getY() + 1, base.getZ()));
		List<CitizenEntity> bodies = new ArrayList<>();
		for (int i = 1; i <= 2; i++) {
			Citizen record = new Citizen(i, "Pen", false, false);
			village.citizens.add(record);
			CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
			body.bind(village.id, record.id);
			body.setPos(base.getX() + 2.5 + i, base.getY() + 1, base.getZ() + 2.5);
			body.setPersistenceRequired();
			level.addFreshEntity(body);
			body.getInventory().addItem(new ItemStack(Items.BREAD, 12));
			bodies.add(body);
		}
		AABB area = new AABB(base).inflate(48);
		context.runAfterDelay(1200, () -> {
			var found = level.getEntitiesOfClass(CitizenEntity.class, area).stream()
				.filter(b -> b.villageId() == village.id).toList();
			context.assertValueEqual(found.size(), 2, "citizens ");
			context.assertTrue(found.stream().noneMatch(CitizenEntity::isBaby), "no baby");
			TestKingdoms.remove(CivServer.get(level.getServer()).state(), village);
			context.succeed();
		});
	}

	@GameTest
	public void levelFromTradingSurvivesShow(GameTestHelper context) {
		CitizenEntity body = spawn(context, 2, 2);
		Citizen record = record(Job.TRADER);
		body.show(record);
		body.setVillagerData(body.getVillagerData().withLevel(2));
		body.show(record);
		context.assertValueEqual(body.getVillagerData().level(), 2, "level");
		context.succeed();
	}

	@GameTest
	public void unknownVariantFallsBackToPlains(GameTestHelper context) {
		CitizenEntity body = spawn(context, 2, 2);
		Citizen record = record(Job.BUILDER);
		record.variant = "nomod:gone";
		body.show(record);
		context.assertTrue(body.getVillagerData().type().is(net.minecraft.world.entity.npc.villager.VillagerType.PLAINS),
			"plains");
		context.succeed();
	}

	@GameTest
	public void doorwayTrafficForgetsEveryBody(GameTestHelper context) {
		context.setBlock(new BlockPos(2, 1, 3), Blocks.OAK_FENCE_GATE);
		CitizenEntity first = walker(context, 2, 3, 4);
		CitizenEntity second = walker(context, 4, 3, 2);
		DoorwayTraffic.update(first);
		DoorwayTraffic.update(second);
		context.assertTrue(DoorwayTraffic.mustYield(second).isPresent(), "the second body yields to the first");
		DoorwayTraffic.clear();
		context.assertTrue(DoorwayTraffic.mustYield(second).isEmpty(), "no body is kept");
		context.succeed();
	}

	private static CitizenEntity walker(GameTestHelper context, int... rows) {
		CitizenEntity body = CivEntities.CITIZEN.create(context.getLevel(), EntitySpawnReason.COMMAND);
		body.setPos(Vec3.atBottomCenterOf(context.absolutePos(new BlockPos(2, 1, rows[0]))));
		List<Node> nodes = new ArrayList<>();
		for (int row : rows) {
			BlockPos at = context.absolutePos(new BlockPos(2, 1, row));
			nodes.add(new Node(at.getX(), at.getY(), at.getZ()));
		}
		body.getNavigation().moveTo(new Path(nodes, nodes.getLast().asBlockPos(), true), 0.5);
		return body;
	}

	@GameTest(maxTicks = 60)
	public void passedDoorStaysOpenWhileSomeoneIsInTheDoorway(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		BlockPos door = context.absolutePos(new BlockPos(2, 1, 2));
		BlockState lower = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.OPEN, true);
		level.setBlock(door, lower.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 2);
		level.setBlock(door.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
		Villager body = EntityTypes.VILLAGER.spawn(level, context.absolutePos(new BlockPos(2, 1, 3)),
			EntitySpawnReason.COMMAND);
		body.setNoAi(true);
		DoorClosing.remember(level, door);
		context.runAfterDelay(5, () -> {
			DoorClosing.tick(level);
			context.assertTrue(level.getBlockState(door).getValue(DoorBlock.OPEN), "open while a citizen is in the doorway");
			body.discard();
		});
		context.runAfterDelay(10, () -> {
			DoorClosing.tick(level);
			context.assertFalse(level.getBlockState(door).getValue(DoorBlock.OPEN), "closed once the doorway is clear");
			context.succeed();
		});
	}
}
