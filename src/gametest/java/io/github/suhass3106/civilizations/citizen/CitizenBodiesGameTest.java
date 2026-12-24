package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.trading.MerchantOffers;
import io.github.suhass3106.civilizations.construction.BlockStrings;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class CitizenBodiesGameTest {
	private static final int FIRST_ID = 9301;
	private static final int FAR = 12_000;

	private static BlockState bed(String part) {
		return BlockStrings.parse("minecraft:red_bed[facing=north,occupied=false,part=" + part + "]").orElseThrow();
	}

	private static Village village(GameTestHelper context, int id) {
		TestVillages.floor(context);
		BlockPos centre = context.absolutePos(new BlockPos(8, 1, 8));
		Village village = TestVillages.contented(context.getLevel().getServer(), id,
			new Pos(centre.getX(), centre.getY(), centre.getZ()));
		io.github.suhass3106.civilizations.world.TestCleanup.onFinish(context, () -> forget(context, village));
		return village;
	}

	private static Citizen citizen(Village village, Job job) {
		Citizen citizen = new Citizen(village.newId(), "Ann", false, false);
		citizen.job = job;
		village.citizens.add(citizen);
		return citizen;
	}

	private static void forget(GameTestHelper context, Village village) {
		TestKingdoms.remove(CivServer.get(context.getLevel().getServer()).state(), village);
	}

	private static CitizenEntity body(GameTestHelper context, Village village, Citizen citizen, int x) {
		ServerLevel level = context.getLevel();
		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, citizen.id);
		BlockPos pos = context.absolutePos(new BlockPos(x, 1, 2));
		body.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		body.setPersistenceRequired();
		level.addFreshEntity(body);
		return body;
	}

	private static int count(GameTestHelper context, Village village, Citizen citizen) {
		AABB area = new AABB(context.absolutePos(BlockPos.ZERO)).inflate(48);
		return (int) context.getLevel().getEntitiesOfClass(CitizenEntity.class, area).stream()
			.filter(b -> b.villageId() == village.id && b.citizenId() == citizen.id && b.isAlive())
			.count();
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void missingBodyRespawnsAfterDelay(GameTestHelper context) {
		Village village = village(context, FIRST_ID);
		Citizen citizen = citizen(village, Job.BUILDER);
		context.runAfterDelay(60, () -> context.assertValueEqual(count(context, village, citizen), 0, "bodies at 60"));
		context.runAfterDelay(100, () -> context.succeedWhen(() -> {
			var registered = CivServer.get(context.getLevel().getServer()).bodies().body(village.id, citizen.id);
			context.assertTrue(registered.isPresent(), "no body yet");
			CitizenEntity found = registered.get();
			double distance = Math.hypot(found.getX() - village.centre.x() - 0.5, found.getZ() - village.centre.z() - 0.5);
			context.assertTrue(distance <= 6, "near the centre: " + distance);
			forget(context, village);
		}));
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void farVillageDoesNotLoadChunks(GameTestHelper context) {
		BlockPos centre = context.absolutePos(new BlockPos(FAR, 1, FAR));
		Village village = TestVillages.contented(context.getLevel().getServer(), FIRST_ID + 30,
			new Pos(centre.getX(), centre.getY(), centre.getZ()));
		io.github.suhass3106.civilizations.world.TestCleanup.onFinish(context, () -> forget(context, village));
		citizen(village, Job.FARMER);
		context.onEachTick(() -> context.assertTrue(
			context.getLevel().getChunkSource().getChunkNow(centre.getX() >> 4, centre.getZ() >> 4) == null,
			"the chunk of a far village is loaded"));
		context.runAfterDelay(60, context::succeed);
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void duplicateOnLoadIsDiscarded(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 1);
		Citizen citizen = citizen(village, Job.BUILDER);
		CitizenEntity first = body(context, village, citizen, 2);
		CitizenEntity second = body(context, village, citizen, 3);
		context.runAfterDelay(5, () -> {
			context.assertTrue(first.isAlive() && second.isRemoved(), "only the first body stays");
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void bodyOfRemovedRecordIsDiscarded(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 2);
		Citizen citizen = citizen(village, Job.BUILDER);
		CitizenEntity body = body(context, village, citizen, 2);
		village.citizens.remove(citizen);
		context.runAfterDelay(30, () -> {
			context.assertTrue(body.isRemoved(), "body removed");
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void deathMarksRecordDead(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 3);
		Citizen citizen = citizen(village, Job.BUILDER);
		CitizenEntity body = body(context, village, citizen, 2);
		context.runAfterDelay(5, () -> body.kill(context.getLevel()));
		context.runAfterDelay(300, () -> {
			context.assertTrue(citizen.dead, "record dead");
			context.assertValueEqual(village.chronicle.getLast(), "Ann died", "chronicle");
			context.assertValueEqual(count(context, village, citizen), 0, "no new body");
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 400)
	public void respawnsInOwnBed(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 4);
		Citizen citizen = citizen(village, Job.BUILDER);
		BlockPos head = context.absolutePos(new BlockPos(12, 1, 12));
		BlockPos foot = head.relative(Direction.SOUTH);
		ServerLevel level = context.getLevel();
		context.runAfterDelay(10, () -> {
			level.setBlock(foot, bed("foot"), 3);
			level.setBlock(head, bed("head"), 3);
			Pos origin = new Pos(head.getX() - 1, head.getY(), head.getZ() - 1);
			Set<Pos> footprint = Set.of(new Pos(head.getX(), head.getY(), head.getZ()),
				new Pos(foot.getX(), foot.getY(), foot.getZ()));
			village.buildings.add(new Building(village.newId(), Building.HOUSE, 1, origin, 0, footprint, 1, 0));
			citizen.homeBuildingId = village.buildings.get(village.buildings.size() - 1).id();
		});
		context.runAfterDelay(100, () -> context.succeedWhen(() -> {
			var registered = CivServer.get(level.getServer()).bodies().body(village.id, citizen.id);
			context.assertTrue(registered.isPresent(), "no body yet");
			CitizenEntity found = registered.get();
			context.assertTrue(Math.hypot(found.getX() - head.getX() - 0.5, found.getZ() - head.getZ() - 0.5) <= 3,
				"near the bed");
			forget(context, village);
		}));
	}

	@GameTest(setupTicks = 0, maxTicks = 100)
	public void traderDataIsStoredOnUnload(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, FIRST_ID + 5);
		Citizen citizen = citizen(village, Job.TRADER);
		Villager source = EntityTypes.VILLAGER.spawn(level, context.absolutePos(new BlockPos(5, 1, 5)),
			EntitySpawnReason.COMMAND);
		source.setVillagerData(source.getVillagerData().withProfession(level.registryAccess(),
			VillagerProfession.LIBRARIAN));
		source.getOffers();
		citizen.tradeData = TradeData.of(source).encode(level.registryAccess());
		CitizenEntity body = body(context, village, citizen, 2);
		context.runAfterDelay(3, () -> {
			body.getOffers().get(0).increaseUses();
			body.discard();
		});
		context.runAfterDelay(10, () -> {
			MerchantOffers stored = TradeData.decode(citizen.tradeData, level.registryAccess()).orElseThrow().offers();
			context.assertValueEqual(stored.get(0).getUses(), 1, "uses stored");
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0, maxTicks = 200, manualOnly = true)
	public void tradeUsesSurviveJobChange(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, FIRST_ID + 6);
		Citizen citizen = citizen(village, Job.TRADER);
		citizen.jobOverride = Job.TRADER;
		Villager source = EntityTypes.VILLAGER.spawn(level, context.absolutePos(new BlockPos(5, 1, 5)),
			EntitySpawnReason.COMMAND);
		source.setVillagerData(source.getVillagerData().withProfession(level.registryAccess(),
			VillagerProfession.LIBRARIAN));
		source.getOffers();
		citizen.tradeData = TradeData.of(source).encode(level.registryAccess());
		CitizenEntity body = body(context, village, citizen, 2);
		context.runAfterDelay(3, () -> {
			body.getOffers().get(0).increaseUses();
			citizen.job = Job.BUILDER;
			citizen.jobOverride = Job.BUILDER;
		});
		context.runAfterDelay(40, () -> {
			MerchantOffers stored = TradeData.decode(citizen.tradeData, level.registryAccess()).orElseThrow().offers();
			context.assertValueEqual(stored.get(0).getUses(), 1, "uses stored after the job change");
			citizen.job = Job.TRADER;
			citizen.jobOverride = Job.TRADER;
		});
		context.runAfterDelay(80, () -> {
			context.assertValueEqual(body.getOffers().get(0).getUses(), 1, "uses back as trader");
			forget(context, village);
			context.succeed();
		});
	}
}
