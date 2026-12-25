package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.portal.NetherRoad;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLink;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class NetherRoadGameTest {
	private static final String ENVIRONMENT = "civilizations:battles";
	private static final int FAR = 24_000;
	private static final int APART = 1_600;
	private static final int BETWEEN_PORTALS = 240;
	private static final int LAVA = 6;
	private static final int TIME = 2_400;
	private static final double ALMOST_STILL = 0.0001;

	private static final class Scene {
		final GameTestHelper context;
		final CivServer civ;
		final CivWorldState state;
		final ServerLevel nether;
		final Village first;
		final Village second;
		final Kingdom kingdom;
		final PortalLink link;
		final NetherRoad road;

		Scene(GameTestHelper context, int id) {
			this.context = context;
			civ = CivServer.get(context.getLevel().getServer());
			state = civ.state();
			nether = context.getLevel().getServer().getLevel(Level.NETHER);
			Pos portal = new Pos(FAR + (id % 100) * APART, 64, FAR);
			first = new Village(id, "First " + id, portal, 1L);
			second = new Village(id + 1, "Second " + id, portal.offset(BETWEEN_PORTALS, 0, BETWEEN_PORTALS), 1L);
			kingdom = TestKingdoms.ruled(state, first);
			state.villages.add(second);
			Kingdoms.addVillage(state, kingdom, second);
			state.military.ruinedPortals.put(first.id, first.centre);
			state.military.ruinedPortals.put(second.id, second.centre);
			link = new PortalLink(state.military.newId(), kingdom.id, first.id, second.id, first.centre, second.centre,
				civ.netherRoads().size().orElseThrow());
			state.military.portalLinks.add(link);
			road = link.road();
			force(true);
			TestCleanup.onFinish(context, () -> {
				force(false);
				state.military.portalLinks.remove(link);
				state.military.ruinedPortals.remove(first.id);
				state.military.ruinedPortals.remove(second.id);
				state.military.messages.removeIf(message -> message.kingdomId() == kingdom.id);
				state.villages.remove(second);
				TestKingdoms.remove(state, first);
			});
		}

		private void force(boolean forced) {
			AABB box = new AABB(LevelGround.vector(road.firstPlace()), LevelGround.vector(road.secondPlace())).inflate(16);
			for (int x = (int) box.minX >> 4; x <= (int) box.maxX >> 4; x++) {
				for (int z = (int) box.minZ >> 4; z <= (int) box.maxZ >> 4; z++) {
					nether.setChunkForced(x, z, forced);
				}
			}
		}

		void assertLoaded() {
			context.assertTrue(isTicking(road.firstPlace()) && isTicking(road.bendPlace()) && isTicking(road.secondPlace()),
				"the Nether is not loaded yet");
		}

		private boolean isTicking(Vec3d place) {
			return nether.isPositionEntityTicking(LevelGround.block(place));
		}

		void finish() {
			link.finishedParts = road.parts().size();
			civ.netherRoads().update(civ, false);
			context.assertValueEqual(link.laid.size(), road.parts().size(), "parts in the world");
		}

		March inTheRoad() {
			Vec3d entrance = NetherRoadGameTest.middle(first.centre);
			return new March(entrance, List.of(March.Leg.portal(road.firstPlace(), link.id),
				new March.Leg(road.bendPlace(), ALMOST_STILL), new March.Leg(road.secondPlace(), ALMOST_STILL),
				March.Leg.portal(NetherRoadGameTest.middle(second.centre), link.id)), 10);
		}
	}

	private static Vec3d middle(Pos pos) {
		return new Vec3d(pos.x() + 0.5, pos.y(), pos.z() + 0.5);
	}

	private static void assertFree(Scene scene, Vec3d from, Vec3d to) {
		int steps = (int) to.subtract(from).horizontalLength();
		LevelGround ground = new LevelGround(scene.nether);
		for (int i = 0; i <= steps; i++) {
			Vec3d place = from.lerp(to, (double) i / steps);
			scene.context.assertTrue(ground.canStand(place), "a soldier can stand at " + place);
		}
	}

	@GameTest(maxTicks = TIME)
	public void roadGoesThroughLavaAndIsClosed(GameTestHelper context) {
		Scene scene = new Scene(context, 9900);
		BlockPos bend = LevelGround.block(scene.road.bendPlace());
		context.startSequence()
			.thenWaitUntil(scene::assertLoaded)
			.thenExecute(() -> {
				BlockPos.betweenClosed(bend.offset(-LAVA, -LAVA, -LAVA), bend.offset(LAVA, LAVA, LAVA))
					.forEach(pos -> scene.nether.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState()));
				scene.finish();
			})
			.thenIdle(100)
			.thenExecute(() -> {
				assertFree(scene, scene.road.firstPlace(), scene.road.bendPlace());
				assertFree(scene, scene.road.bendPlace(), scene.road.secondPlace());
				for (Vec3d end : List.of(scene.road.firstPlace(), scene.road.secondPlace())) {
					BlockPos place = LevelGround.block(end);
					context.assertTrue(BlockPos.betweenClosedStream(place.offset(-2, 0, -2), place.offset(2, 2, 2))
						.anyMatch(pos -> scene.nether.getBlockState(pos).is(Blocks.NETHER_PORTAL)), "a portal at the end");
				}
				scene.civ.netherRoads().update(scene.civ, true);
				context.assertTrue(scene.link.isOpen(), "the whole road is open");
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = TIME)
	public void playerCanBlockTheRoad(GameTestHelper context) {
		Scene scene = new Scene(context, 9902);
		context.startSequence()
			.thenWaitUntil(scene::assertLoaded)
			.thenExecute(() -> {
				scene.finish();
				BlockPos place = LevelGround.block(scene.road.bendPlace());
				BlockPos.betweenClosed(place.offset(-1, 0, 0), place.offset(1, 1, 0))
					.forEach(pos -> scene.nether.setBlockAndUpdate(pos, Blocks.COBBLESTONE.defaultBlockState()));
				scene.civ.netherRoads().update(scene.civ, true);
				context.assertValueEqual(scene.link.broken.size(), 1, "broken parts");
				context.assertFalse(scene.link.isOpen(), "the road is open");
				int part = scene.link.broken.iterator().next();
				scene.link.broken.clear();
				scene.link.laid.remove(part);
				scene.civ.netherRoads().update(scene.civ, true);
				context.assertTrue(scene.link.isOpen(), "the repaired road is open");
				context.assertTrue(scene.nether.getBlockState(place).isAir(), "the way is free");
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = TIME)
	public void messengerInTheRoadCanBeStopped(GameTestHelper context) {
		Scene scene = new Scene(context, 9904);
		Citizen messenger = new Citizen(scene.first.newId(), "Ann", false, false);
		scene.first.citizens.add(messenger);
		scene.first.food = 1_000_000;
		March march = scene.inTheRoad();
		BlockPos place = LevelGround.block(march.place(march.done()));
		context.startSequence()
			.thenWaitUntil(scene::assertLoaded)
			.thenExecute(() -> {
				scene.finish();
				scene.state.military.messages.add(new Message(scene.state.military.newId(), scene.kingdom.id, 0, "battle_won",
					List.of("Brenn", "Town", "1"), Optional.empty(), Optional.of(new SoldierId(scene.first.id, messenger.id)),
					march, scene.state.lastTick, 1_000_000, false, false));
			})
			.thenWaitUntil(() -> {
				Optional<CitizenEntity> body = scene.civ.bodies().body(scene.first.id, messenger.id);
				context.assertTrue(body.isPresent(), "no body yet");
				context.assertTrue(body.get().level() == scene.nether, "the body is in the Nether");
				context.assertTrue(body.get().blockPosition().closerThan(place, 8), "the body is at the message");
			})
			.thenIdle(60)
			.thenExecute(() -> scene.civ.bodies().body(scene.first.id, messenger.id).orElseThrow().kill(scene.nether))
			.thenWaitUntil(() -> {
				List<ItemEntity> dropped = scene.nether.getEntitiesOfClass(ItemEntity.class, new AABB(place).inflate(12),
					item -> item.getItem().is(CivItems.MESSAGE));
				context.assertValueEqual(dropped.size(), 1, "messages on the ground");
				context.assertTrue(messenger.dead, "the messenger is dead");
			})
			.thenSucceed();
	}

	@GameTest(environment = ENVIRONMENT, maxTicks = TIME)
	public void soldiersInTheRoadHaveBodiesAndHitBack(GameTestHelper context) {
		Scene scene = new Scene(context, 9906);
		BattleField field = new BattleField(context, 9908);
		Army army = field.own(BattleField.SWORDSMAN, 4, 4, 4);
		Soldier soldier = BattleField.soldier(army, 0);
		Vec3d entrance = middle(scene.first.centre);
		context.startSequence()
			.thenWaitUntil(scene::assertLoaded)
			.thenExecute(() -> {
				scene.finish();
				army.march = scene.inTheRoad();
				army.squads.forEach(squad -> squad.members.forEach(member -> member.position = entrance));
			})
			.thenIdle(60)
			.thenExecute(() -> {
				for (Soldier member : army.squads.getFirst().members) {
					SoldierBody body = field.body(member);
					context.assertTrue(body.level() == scene.nether, "the body is in the Nether");
					context.assertValueEqual(member.position, entrance, "the record stays at the portal");
				}
				SoldierBody body = field.body(soldier);
				Zombie zombie = EntityTypes.ZOMBIE.create(scene.nether, EntitySpawnReason.EVENT);
				zombie.setPos(body.position());
				zombie.setNoAi(true);
				zombie.setPersistenceRequired();
				scene.nether.addFreshEntity(zombie);
				TestCleanup.onFinish(context, zombie::discard);
				body.hurtServer(scene.nether, scene.nether.damageSources().mobAttack(zombie), 1);
				context.assertTrue(soldier.healthPart < 1, "the record lost health");
			})
			.thenWaitUntil(() -> context.assertTrue(scene.nether.getEntitiesOfClass(Zombie.class,
				new AABB(field.body(soldier).blockPosition()).inflate(8), zombie -> zombie.getHealth() < zombie.getMaxHealth())
				.size() == 1, "the soldier hits back"))
			.thenExecute(() -> {
				field.body(soldier).kill(scene.nether);
				context.assertTrue(soldier.state == io.github.suhass3106.civilizations.sim.military.SoldierState.DEAD,
					"the dead soldier is in the record");
			})
			.thenSucceed();
	}
}
