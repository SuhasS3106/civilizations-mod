package io.github.suhass3106.civilizations.citizen;

import com.mojang.authlib.GameProfile;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.village.Fine;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestClock;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class GuardGameTest {
	private static final int FIRST_ID = 9501;

	private static GameTestSequence ready(GameTestHelper context) {
		TestVillages.floor(context);
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		boolean wasPaused = civ.clock().paused();
		civ.clock().pause();
		TestClock.dayShift(server);
		TestCleanup.onFinish(context, () -> {
			civ.clock().simTime(civ.worldTime(server));
			if (!wasPaused) {
				civ.clock().resume();
			}
		});
		return context.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(context));
	}

	private static Village village(GameTestHelper context, int id) {
		BlockPos centre = context.absolutePos(new BlockPos(8, 1, 8));
		Village village = TestVillages.contented(context.getLevel().getServer(), id,
			new Pos(centre.getX(), centre.getY(), centre.getZ()));
		village.buildRadius = 24;
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(CivServer.get(context.getLevel().getServer()).state(), village));
		return village;
	}

	private static CitizenEntity spawnCitizen(GameTestHelper context, Village village, int id, Job job, boolean child,
			int dx, int dz) {
		Citizen record = new Citizen(id, "C" + id, child, false);
		record.job = job;
		record.jobOverride = job;
		village.citizens.add(record);
		ServerLevel level = context.getLevel();
		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, record.id);
		BlockPos pos = context.absolutePos(new BlockPos(dx, 1, dz));
		body.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
		body.setPersistenceRequired();
		level.addFreshEntity(body);
		body.show(record);
		TestCleanup.onFinish(context, body::discard);
		return body;
	}

	public static ServerPlayer playerAt(GameTestHelper context, int dx, int dz) {
		ServerLevel level = context.getLevel();
		MinecraftServer server = level.getServer();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(
			new GameProfile(UUID.randomUUID(), "guard-test"), false);
		ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		BlockPos pos = context.absolutePos(new BlockPos(dx, 1, dz));
		player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
		TestCleanup.onFinish(context, () -> server.getPlayerList().remove(player));
		return player;
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void hostilePlayerIsAttacked(GameTestHelper context) {
		AtomicReference<CitizenEntity> guardRef = new AtomicReference<>();
		AtomicReference<ServerPlayer> playerRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID);
				ServerPlayer player = playerAt(context, 12, 8);
				Kingdom k = Kingdoms.of(CivServer.get(context.getLevel().getServer()).state(), village.id).orElseThrow();
				k.reputation.put(new PlayerRef(player.getUUID()), -60);
				guardRef.set(spawnCitizen(context, village, 2, Job.GUARD, false, 6, 8));
				playerRef.set(player);
			})
			.thenWaitUntil(() -> {
				context.assertTrue(guardRef.get().getTarget() == playerRef.get(), "guard targets hostile player");
				context.assertTrue(playerRef.get().getHealth() < playerRef.get().getMaxHealth(), "player took damage");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void hostileCitizenSwingsAnAxe(GameTestHelper context) {
		AtomicReference<CitizenEntity> citizenRef = new AtomicReference<>();
		AtomicReference<Kingdom> kingdomRef = new AtomicReference<>();
		AtomicReference<PlayerRef> playerRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 20);
				ServerPlayer player = playerAt(context, 10, 8);
				kingdomRef.set(Kingdoms.of(CivServer.get(context.getLevel().getServer()).state(), village.id).orElseThrow());
				playerRef.set(new PlayerRef(player.getUUID()));
				kingdomRef.get().reputation.put(playerRef.get(), -60);
				citizenRef.set(spawnCitizen(context, village, 2, Job.IDLE, false, 8, 8));
			})
			.thenWaitUntil(() -> {
				context.assertTrue(citizenRef.get().isAggressive(), "citizen raises the axe");
				context.assertTrue(citizenRef.get().getMainHandItem().is(Items.STONE_AXE), "citizen holds an axe");
				context.assertTrue(citizenRef.get().getAttackAnim(1) > 0, "the swing moves");
			})
			.thenExecute(() -> kingdomRef.get().reputation.put(playerRef.get(), 0))
			.thenWaitUntil(() -> {
				context.assertTrue(!citizenRef.get().isAggressive(), "citizen lowers the arms");
				context.assertTrue(citizenRef.get().getAttackAnim(1) == 0, "the swing ends");
			})
			.thenSucceed();
	}

	private static void wearProtectedNetherite(ServerPlayer player, Item chest) {
		Holder<Enchantment> protection = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
			.getOrThrow(Enchantments.PROTECTION);
		Map.of(EquipmentSlot.HEAD, Items.NETHERITE_HELMET, EquipmentSlot.LEGS, Items.NETHERITE_LEGGINGS,
			EquipmentSlot.FEET, Items.NETHERITE_BOOTS, EquipmentSlot.CHEST, chest)
			.forEach((slot, item) -> {
				ItemStack piece = new ItemStack(item);
				if (item != Items.ELYTRA) {
					piece.enchant(protection, 4);
				}
				player.setItemSlot(slot, piece);
			});
		player.doTick();
	}

	private static void keepGolemsAway(GameTestHelper context, Village village) {
		long today = CivServer.get(context.getLevel().getServer()).state().lastTick / Simulation.DAY_TICKS;
		village.golemDeathDays.addAll(List.of(today, today));
	}

	private static void assertHitCosts(GameTestHelper context, int id, Job job, Item chest, int armour, float limit) {
		AtomicReference<ServerPlayer> playerRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, id);
				keepGolemsAway(context, village);
				ServerPlayer player = playerAt(context, 10, 8);
				wearProtectedNetherite(player, chest);
				context.assertValueEqual(player.getArmorValue(), armour, "armour points of the player");
				Kingdom kingdom = Kingdoms.of(CivServer.get(context.getLevel().getServer()).state(), village.id)
					.orElseThrow();
				kingdom.reputation.put(new PlayerRef(player.getUUID()), -60);
				spawnCitizen(context, village, 2, job, false, 8, 8);
				playerRef.set(player);
			})
			.thenWaitUntil(() -> context.assertTrue(playerRef.get().getHealth() < playerRef.get().getMaxHealth(),
				"waiting for the first hit"))
			.thenExecute(() -> {
				float lost = playerRef.get().getMaxHealth() - playerRef.get().getHealth();
				context.assertTrue(lost <= limit, "one hit costs " + lost + " (limit " + limit + ")");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 400)
	public void fullArmourStopsMostOfAnAxe(GameTestHelper context) {
		assertHitCosts(context, FIRST_ID + 21, Job.IDLE, Items.NETHERITE_CHESTPLATE, 20, 1.5F);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 400)
	public void fullArmourStopsMostOfASword(GameTestHelper context) {
		assertHitCosts(context, FIRST_ID + 22, Job.GUARD, Items.NETHERITE_CHESTPLATE, 20, 1.5F);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 400)
	public void armourUnderAnElytraStopsAPartOfAnAxe(GameTestHelper context) {
		assertHitCosts(context, FIRST_ID + 23, Job.IDLE, Items.ELYTRA, 12, 4.0F);
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void neutralPlayerIsNot(GameTestHelper context) {
		AtomicReference<CitizenEntity> guardRef = new AtomicReference<>();
		AtomicReference<ServerPlayer> playerRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 1);
				ServerPlayer player = playerAt(context, 10, 8);
				guardRef.set(spawnCitizen(context, village, 2, Job.GUARD, false, 8, 8));
				playerRef.set(player);
			})
			.thenIdle(30)
			.thenExecute(() -> {
				context.assertTrue(guardRef.get().getTarget() != playerRef.get(), "guard ignores neutral player");
				context.assertValueEqual(playerRef.get().getHealth(), playerRef.get().getMaxHealth(), "full health");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void childFlees(GameTestHelper context) {
		AtomicReference<CitizenEntity> childRef = new AtomicReference<>();
		AtomicReference<Vec3> startRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 2);
				ServerPlayer player = playerAt(context, 9, 8);
				Kingdom k = Kingdoms.of(CivServer.get(context.getLevel().getServer()).state(), village.id).orElseThrow();
				k.reputation.put(new PlayerRef(player.getUUID()), -60);
				CitizenEntity child = spawnCitizen(context, village, 2, Job.IDLE, true, 8, 8);
				childRef.set(child);
				startRef.set(child.position());
			})
			.thenWaitUntil(() -> {
				context.assertTrue(childRef.get().position().distanceTo(startRef.get()) > 2.0, "child flees hostile player");
				context.assertTrue(childRef.get().getTarget() == null, "child does not attack");
			})
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 400)
	public void guardKillsAZombie(GameTestHelper context) {
		AtomicReference<Zombie> zombieRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 3);
				spawnCitizen(context, village, 2, Job.GUARD, false, 8, 8);
				Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(11, 1, 8));
				zombie.setNoAi(false);
				zombie.setHealth(10.0f);
				zombieRef.set(zombie);
			})
			.thenWaitUntil(() -> context.assertTrue(zombieRef.get().isDeadOrDying() || !zombieRef.get().isAlive(),
				"zombie killed by guard"))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void fineStopsTheAttack(GameTestHelper context) {
		AtomicReference<CitizenEntity> guardRef = new AtomicReference<>();
		AtomicReference<ServerPlayer> playerRef = new AtomicReference<>();
		AtomicReference<Kingdom> kingdomRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 4);
				ServerPlayer player = playerAt(context, 12, 8);
				Kingdom k = Kingdoms.of(CivServer.get(context.getLevel().getServer()).state(), village.id).orElseThrow();
				k.reputation.put(new PlayerRef(player.getUUID()), -60);
				player.getInventory().add(new ItemStack(CivItems.CROWN, 120));
				guardRef.set(spawnCitizen(context, village, 2, Job.GUARD, false, 8, 8));
				playerRef.set(player);
				kingdomRef.set(k);
			})
			.thenWaitUntil(() -> context.assertTrue(guardRef.get().getTarget() == playerRef.get(), "guard attacks"))
			.thenExecute(() -> {
				context.assertTrue(Fine.pay(playerRef.get(), kingdomRef.get()), "fine paid");
			})
			.thenExecute(() -> context.assertTrue(guardRef.get().getTarget() == null, "guard stops immediately"))
			.thenSucceed();
	}

	@GameTest(environment = "civilizations:guards", setupTicks = 0, maxTicks = 200)
	public void deadGuardIsRemovedFromTheRecords(GameTestHelper context) {
		AtomicReference<Village> villageRef = new AtomicReference<>();
		AtomicReference<CitizenEntity> guardRef = new AtomicReference<>();
		ready(context)
			.thenExecute(() -> {
				Village village = village(context, FIRST_ID + 5);
				villageRef.set(village);
				guardRef.set(spawnCitizen(context, village, 2, Job.GUARD, false, 8, 8));
				ServerLevel level = context.getLevel();
				guardRef.get().hurtServer(level, level.damageSources().genericKill(), 1000.0f);
			})
			.thenExecute(() -> {
				Citizen dead = villageRef.get().citizens.stream().filter(c -> c.id == 2).findFirst().orElseThrow();
				context.assertTrue(dead.dead, "guard record marked dead");
				context.assertTrue(CivServer.get(context.getLevel().getServer()).bodies()
					.body(villageRef.get().id, 2).isEmpty(), "body removed from registry");
			})
			.thenSucceed();
	}
}
