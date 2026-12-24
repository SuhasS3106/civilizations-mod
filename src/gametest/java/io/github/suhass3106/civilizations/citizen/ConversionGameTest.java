package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.AABB;

public final class ConversionGameTest {
	private static final int FIRST_ID = 9361;

	private static BlockPos centre(GameTestHelper context) {
		return context.absolutePos(new BlockPos(8, 1, 8));
	}

	private static Village village(GameTestHelper context, int id) {
		TestVillages.floor(context);
		BlockPos c = centre(context);
		Village village = TestVillages.contented(context.getLevel().getServer(), id, new Pos(c.getX(), c.getY(), c.getZ()));
		village.buildRadius = 32;
		io.github.suhass3106.civilizations.world.TestCleanup.onFinish(context, () -> forget(context, village));
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		TestKingdoms.remove(CivServer.get(context.getLevel().getServer()).state(), village);
	}

	private static Villager villager(GameTestHelper context, int dx, VillagerProfession... unused) {
		BlockPos at = centre(context).offset(dx, 0, 0);
		return EntityTypes.VILLAGER.spawn(context.getLevel(), at, EntitySpawnReason.COMMAND);
	}

	private static void setProfession(GameTestHelper context, Villager villager, net.minecraft.resources.ResourceKey<VillagerProfession> key) {
		villager.setVillagerData(villager.getVillagerData().withProfession(context.getLevel().registryAccess(), key));
		villager.setVillagerXp(1);
		villager.getOffers();
	}

	private static List<CitizenEntity> bodies(GameTestHelper context, Village village) {
		AABB area = new AABB(centre(context)).inflate(48);
		return context.getLevel().getEntitiesOfClass(CitizenEntity.class, area).stream()
			.filter(b -> b.villageId() == village.id).toList();
	}

	@GameTest(setupTicks = 20, maxTicks = 100)
	public void arrivingVillagersKeepTheirData(GameTestHelper context) {
		Village village = village(context, FIRST_ID);
		village.buildRadius = 4;
		Villager farmer = villager(context, 0);
		setProfession(context, farmer, VillagerProfession.FARMER);
		farmer.setCustomName(net.minecraft.network.chat.Component.literal("Bob"));
		int offers = farmer.getOffers().size();
		Villager baby = villager(context, 1);
		baby.setBaby(true);
		Villager nitwit = villager(context, 2);
		setProfession(context, nitwit, VillagerProfession.NITWIT);
		context.runAfterDelay(25, () -> {
			context.assertTrue(farmer.isRemoved() && baby.isRemoved() && nitwit.isRemoved(), "villagers replaced");
			List<CitizenEntity> bodies = bodies(context, village);
			Citizen bob = village.citizens.stream().filter(c -> c.name.equals("Bob")).findFirst().orElseThrow();
			CitizenEntity body = bodies.stream().filter(b -> b.citizenId() == bob.id).findFirst().orElseThrow();
			context.assertValueEqual(body.getOffers().size(), offers, "offers kept");
			context.assertTrue(village.citizens.stream().anyMatch(c -> c.child), "a child record");
			context.assertTrue(village.citizens.stream().anyMatch(c -> c.nitwit), "a nitwit record");
			context.assertTrue(bodies.stream().anyMatch(CitizenEntity::isBaby), "a baby body");
			bodies.forEach(Entity::discard);
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 20, maxTicks = 100)
	public void arrivingVillagerBecomesCitizen(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 4);
		village.buildRadius = 2;
		village.jobTargets.clear();
		Villager librarian = villager(context, 0);
		setProfession(context, librarian, VillagerProfession.LIBRARIAN);
		context.runAfterDelay(45, () -> {
			context.assertValueEqual(bodies(context, village).size(), 1, "bodies");
			Citizen record = village.citizens.stream().filter(c -> c.job == Job.TRADER).findFirst()
				.orElseThrow(() -> new IllegalStateException("jobs " + village.citizens.stream().map(c -> c.name + c.job + c.child).toList() + village.jobTargets));
			context.assertValueEqual(village.jobTargets.get(Job.TRADER), 1, "trader target");
			context.assertTrue(record.tradeData != null, "trade data");
			bodies(context, village).forEach(Entity::discard);
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 20, maxTicks = 100)
	public void curedVillagerJoinsAnNpcVillage(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 7);
		village.buildRadius = 2;
		ZombieVillager zombie = EntityTypes.ZOMBIE_VILLAGER.spawn(context.getLevel(), centre(context), EntitySpawnReason.COMMAND);
		zombie.convertTo(EntityTypes.VILLAGER, ConversionParams.single(zombie, false, false), cured -> {
		});
		context.runAfterDelay(45, () -> {
			context.assertTrue(CivServer.get(context.getLevel().getServer()).state().kingdoms.stream()
				.anyMatch(k -> k.villageIds.contains(village.id) && k.rulers.isEmpty()), "an NPC kingdom");
			context.assertValueEqual(village.citizens.size(), 1, "citizens");
			context.assertValueEqual(bodies(context, village).size(), 1, "bodies");
			bodies(context, village).forEach(Entity::discard);
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 20, maxTicks = 100, manualOnly = true)
	public void villagerOutsideRadiusStaysVanilla(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 5);
		village.buildRadius = 2;
		Villager far = villager(context, 6);
		context.runAfterDelay(45, () -> {
			context.assertTrue(far.isAlive() && far.getType() == EntityTypes.VILLAGER, "still vanilla");
			far.discard();
			forget(context, village);
			context.succeed();
		});
	}

	@GameTest(setupTicks = 0)
	public void zombieConversionMarksDead(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		Village village = village(context, FIRST_ID + 6);
		Citizen record = new Citizen(village.newId(), "Ann", false, false);
		village.citizens.add(record);
		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, record.id);
		BlockPos at = centre(context);
		body.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		level.addFreshEntity(body);
		body.convertTo(EntityTypes.ZOMBIE_VILLAGER, ConversionParams.single(body, true, true), z -> {
		});
		context.assertTrue(record.dead, "record dead");
		forget(context, village);
		context.succeed();
	}
}
