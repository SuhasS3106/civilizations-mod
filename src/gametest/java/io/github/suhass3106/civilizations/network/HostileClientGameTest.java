package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.military.ArmyOrders;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftDriving;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import io.github.suhass3106.civilizations.network.ArmyPayloads.OrderSquads;
import io.github.suhass3106.civilizations.network.ArmyPayloads.TargetKind;
import io.github.suhass3106.civilizations.network.ArmyPayloads.TargetWish;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Orders;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class HostileClientGameTest {
	private static final AtomicInteger NEXT_ID = new AtomicInteger(9410);

	private static Kingdom kingdomWithVillage(CivWorldState state, int id, BlockPos base, ServerPlayer ruler) {
		Village village = new Village(id, "HostileTown" + id, new Pos(base.getX(), base.getY(), base.getZ()), id);
		Kingdom kingdom = new Kingdom(id);
		kingdom.name = "HostileRealm" + id;
		kingdom.villageIds.add(village.id);
		kingdom.capitalId = village.id;
		if (ruler != null) {
			kingdom.rulers.add(new PlayerRef(ruler.getUUID()));
		}
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return kingdom;
	}

	private static void cleanup(GameTestHelper context, List<Integer> ids, List<ServerPlayer> players) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> ids.contains(v.id));
		state.kingdoms.removeIf(k -> ids.contains(k.id));
		state.military.armies.removeIf(a -> ids.contains(a.kingdomId));
		state.military.records.votes.removeIf(v -> ids.contains(v.kingdomId()));
		for (ServerPlayer player : players) {
			MockPlayers.leave(context.getLevel().getServer(), player);
		}
	}

	@GameTest
	public void foreignSquadOrderIsRefused(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		int idA = NEXT_ID.getAndAdd(2);
		int idB = idA + 1;
		ServerPlayer playerA = MockPlayers.make(context);
		ServerPlayer playerB = MockPlayers.make(context);
		try {
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			Kingdom kA = kingdomWithVillage(civ.state(), idA, base, playerA);
			Kingdom kB = kingdomWithVillage(civ.state(), idB, base.offset(100, 0, 0), playerB);
			Army armyB = Armies.create(civ.state(), kB.id, "ArmyB");
			Squad squadB = Armies.addSquad(civ.state(), armyB, "civilizations:militia",
				new Vec3d(base.getX(), base.getY(), base.getZ()));
			Order before = squadB.order;
			OrderSquads wish = new OrderSquads(List.of(squadB.id), Order.MOVE,
				new TargetWish(TargetKind.PLACE, 0, base.getX() + 10, base.getY(), base.getZ()));
			List<Orders.Result> results = ArmyOrders.give(civ, playerA, wish);
			context.assertTrue(results.isEmpty(), "foreign player order is refused");
			context.assertTrue(squadB.order.equals(before), "foreign squad order unchanged");
			context.assertTrue(kA.id != kB.id, "distinct kingdoms");
			context.succeed();
		} finally {
			cleanup(context, List.of(idA, idB), List.of(playerA, playerB));
		}
	}

	@GameTest
	public void infiniteCoordinateIsRefused(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		int idA = NEXT_ID.getAndIncrement();
		ServerPlayer player = MockPlayers.make(context);
		try {
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			Kingdom k = kingdomWithVillage(civ.state(), idA, base, player);
			Army army = Armies.create(civ.state(), k.id, "ArmyA");
			Squad squad = Armies.addSquad(civ.state(), army, "civilizations:militia",
				new Vec3d(base.getX(), base.getY(), base.getZ()));
			Order before = squad.order;
			OrderSquads bad = new OrderSquads(List.of(squad.id), Order.MOVE,
				new TargetWish(TargetKind.PLACE, 0, Double.POSITIVE_INFINITY, Double.NaN, 0));
			List<Orders.Result> results = ArmyOrders.give(civ, player, bad);
			context.assertTrue(results.isEmpty(), "infinite coordinate refused");
			context.assertTrue(squad.order.equals(before), "squad order unchanged");
			boolean moved = CraftDriving.move(player, 1,
				new CraftMotion(new Vec3d(Double.NaN, 0, 0), 0, 0, 0, 0));
			context.assertFalse(moved, "non-finite craft motion refused");
			context.succeed();
		} finally {
			cleanup(context, List.of(idA), List.of(player));
		}
	}

	@GameTest
	public void floodIsRefused(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		int idA = NEXT_ID.getAndIncrement();
		ServerPlayer player = MockPlayers.make(context);
		try {
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			Kingdom k = kingdomWithVillage(civ.state(), idA, base, player);
			Army army = Armies.create(civ.state(), k.id, "FloodArmy");
			Squad squad = Armies.addSquad(civ.state(), army, "civilizations:militia",
				new Vec3d(base.getX(), base.getY(), base.getZ()));
			OrderSquads wish = new OrderSquads(List.of(squad.id), Order.HOLD,
				new TargetWish(TargetKind.PLACE, 0, base.getX(), base.getY(), base.getZ()));
			int accepted = 0;
			int refused = 0;
			for (int i = 0; i < PayloadGuard.MAX_PER_SECOND + 5; i++) {
				List<Orders.Result> res = ArmyOrders.give(civ, player, wish);
				if (res.isEmpty()) {
					refused++;
				} else {
					accepted++;
				}
			}
			context.assertTrue(accepted <= PayloadGuard.MAX_PER_SECOND, "accepted capped at rate limit");
			context.assertTrue(refused >= 5, "excess flood payloads refused");
			context.succeed();
		} finally {
			cleanup(context, List.of(idA), List.of(player));
		}
	}

	@GameTest
	public void voteForAnotherKingdomIsRefused(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		int idA = NEXT_ID.getAndAdd(3);
		int idB = idA + 1;
		int idC = idA + 2;
		ServerPlayer rulerA = MockPlayers.make(context);
		ServerPlayer memberA = MockPlayers.make(context);
		ServerPlayer outsider = MockPlayers.make(context);
		try {
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			Kingdom kA = kingdomWithVillage(civ.state(), idA, base, rulerA);
			kA.rulers.add(new PlayerRef(memberA.getUUID()));
			Kingdom kB = kingdomWithVillage(civ.state(), idB, base.offset(100, 0, 0), outsider);
			Kingdom kC = kingdomWithVillage(civ.state(), idC, base.offset(200, 0, 0), null);
			Votes.OpenResult opened = Votes.open(civ.state(), kA.id, new PlayerRef(rulerA.getUUID()),
				Vote.Subject.WAR, kC.id, Optional.empty(), List.of(), 100L, 1_000L);
			context.assertTrue(opened instanceof Votes.Opened, "vote opened");
			Vote vote = ((Votes.Opened) opened).vote();
			boolean cast = Votes.cast(civ.state(), vote.id(), new PlayerRef(outsider.getUUID()), Ballot.YES);
			context.assertFalse(cast, "outsider cannot vote in another kingdom");
			context.assertTrue(kB.id != kA.id, "distinct kingdoms");
			context.succeed();
		} finally {
			cleanup(context, List.of(idA, idB, idC), List.of(rulerA, memberA, outsider));
		}
	}

	@GameTest
	public void driverWhoDisconnectsLeavesTheCraftSafe(GameTestHelper context) {
		ServerPlayer driver = MockPlayers.make(context);
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		Vec3d start = new Vec3d(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
		CraftBody body = CraftBody.spawn(context.getLevel(), SampleCraft.TANK.shape(6), CraftMotion.at(start, 0)).orElseThrow();
		try {
			driver.setPos(start.x(), start.y(), start.z());
			driver.startRiding(body, true, true);
			context.assertTrue(driver.getVehicle() == body, "driver boarded craft");
			CraftDriving.leaveSafely(driver);
			context.assertFalse(driver.isPassenger(), "driver dismounted safely");
			context.assertTrue(body.isAlive(), "craft remains alive");
			context.assertTrue(body.getPassengers().isEmpty(), "craft has no stuck driver");
			context.succeed();
		} finally {
			body.discard();
			MockPlayers.leave(context.getLevel().getServer(), driver);
		}
	}

	@GameTest
	public void playerWhoJoinsInABattleGetsTheFullView(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		int idA = NEXT_ID.getAndAdd(2);
		int idB = idA + 1;
		ServerPlayer player = MockPlayers.make(context);
		List<CustomPacketPayload> sent = new ArrayList<>();
		try {
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			player.setPos(base.getX(), base.getY(), base.getZ());
			Kingdom kA = kingdomWithVillage(civ.state(), idA, base, player);
			Kingdom kB = kingdomWithVillage(civ.state(), idB, base.offset(60, 0, 0), null);
			Army armyA = Armies.create(civ.state(), kA.id, "Defenders");
			Army armyB = Armies.create(civ.state(), kB.id, "Attackers");
			Vec3d place = new Vec3d(base.getX(), base.getY(), base.getZ());
			Armies.addSquad(civ.state(), armyA, "civilizations:militia", place);
			Armies.addSquad(civ.state(), armyB, "civilizations:militia", place);
			int battleId = Battles.start(civ.state(), CivServer.battleRules(), armyA, armyB, place, 1L).id;
			civ.viewSync().sender((p, payload) -> {
				if (p.getUUID().equals(player.getUUID())) {
					sent.add(payload);
				}
			});
			civ.viewSync().open(player);
			boolean gotDelta = sent.stream().anyMatch(p -> p instanceof RealmDelta d && !d.parts().isEmpty());
			context.assertTrue(gotDelta, "player joining in battle receives full realm view");
			civ.state().military.battles.removeIf(b -> b.id == battleId);
			context.succeed();
		} finally {
			civ.viewSync().close(player);
			civ.viewSync().sender(net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking::send);
			cleanup(context, List.of(idA, idB), List.of(player));
		}
	}
}
