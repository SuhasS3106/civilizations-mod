package io.github.suhass3106.civilizations.citizen;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ConversionGameTest {
	private static final int FIRST_ID = 9361;

	private static BlockPos centre(GameTestHelper context) {
		return context.absolutePos(new BlockPos(8, 1, 8));
	}

	private static Village village(GameTestHelper context, int id) {
		TestVillages.floor(context);
		BlockPos c = centre(context);
		Village village = TestVillages.contented(context.getLevel().getServer(), id, new Pos(c.getX(), c.getY(), c.getZ()));
		village.status = Village.Status.UNCLAIMED;
		village.buildRadius = 32;
		io.github.suhass3106.civilizations.world.TestCleanup.onFinish(context, () -> forget(context, village));
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		var state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.remove(village);
		state.kingdoms.removeIf(k -> k.villageIds.contains(village.id));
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

	private static int crown(GameTestHelper context, ServerPlayer player, int villageId) throws CommandSyntaxException {
		CommandSourceStack source = player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
		return context.getLevel().getServer().getCommands().getDispatcher().execute("civ crown " + villageId, source);
	}

	private static ServerPlayer player(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		player.setPos(Vec3.atBottomCenterOf(centre(context)));
		return player;
	}

	private static List<CitizenEntity> bodies(GameTestHelper context, Village village) {
		AABB area = new AABB(centre(context)).inflate(48);
		return context.getLevel().getEntitiesOfClass(CitizenEntity.class, area).stream()
			.filter(b -> b.villageId() == village.id).toList();
	}

	@GameTest(setupTicks = 0)
	public void crowningConvertsVillagers(GameTestHelper context) throws CommandSyntaxException {
		Village village = village(context, FIRST_ID);
		Villager farmer = villager(context, 0);
		setProfession(context, farmer, VillagerProfession.FARMER);
		var offers = farmer.getOffers();
		Villager baby = villager(context, 1);
		baby.setBaby(true);
		Villager nitwit = villager(context, 2);
		setProfession(context, nitwit, VillagerProfession.NITWIT);
		try {
			crown(context, player(context), village.id);
			context.assertTrue(farmer.isRemoved() && baby.isRemoved() && nitwit.isRemoved(), "villagers replaced");
			List<CitizenEntity> bodies = bodies(context, village);
			context.assertTrue(bodies.size() >= 3, "citizen bodies");
			Citizen farmerRecord = village.citizens.stream().filter(c -> c.tradeData != null).findFirst().orElseThrow();
			CitizenEntity farmerBody = bodies.stream().filter(b -> b.citizenId() == farmerRecord.id).findFirst().orElseThrow();
			context.assertValueEqual(farmerBody.getOffers().size(), offers.size(), "offers kept");
			context.assertTrue(village.citizens.stream().anyMatch(c -> c.child), "a child record");
			context.assertTrue(bodies.stream().anyMatch(CitizenEntity::isBaby), "a baby body");
		} finally {
			bodies(context, village).forEach(Entity::discard);
			List.of(farmer, baby, nitwit).forEach(Entity::discard);
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void failedCrownChangesNoVillager(GameTestHelper context) throws CommandSyntaxException {
		Village first = village(context, FIRST_ID + 1);
		Village second = village(context, FIRST_ID + 2);
		ServerPlayer player = player(context);
		try {
			crown(context, player, first.id);
			Villager villager = villager(context, 3);
			int result = crown(context, player, second.id);
			context.assertValueEqual(result, 0, "second crown result");
			context.assertTrue(villager.isAlive() && villager.getType() == EntityTypes.VILLAGER, "villager unchanged");
			villager.discard();
		} finally {
			forget(context, first);
			forget(context, second);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void customNameIsKept(GameTestHelper context) throws CommandSyntaxException {
		Village village = village(context, FIRST_ID + 3);
		Villager villager = villager(context, 0);
		villager.setCustomName(net.minecraft.network.chat.Component.literal("Bob"));
		try {
			crown(context, player(context), village.id);
			context.assertTrue(village.citizens.stream().anyMatch(c -> c.name.equals("Bob")), "Bob");
		} finally {
			bodies(context, village).forEach(Entity::discard);
			villager.discard();
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 20, maxTicks = 100)
	public void arrivingVillagerBecomesCitizen(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 4);
		village.status = Village.Status.RULED;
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
	public void villagerOutsideRadiusStaysVanilla(GameTestHelper context) {
		Village village = village(context, FIRST_ID + 5);
		village.status = Village.Status.RULED;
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
		village.status = Village.Status.RULED;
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
