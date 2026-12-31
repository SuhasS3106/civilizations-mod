package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.OrderLine;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTaxRate;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTrainStops;
import io.github.suhass3106.civilizations.network.RealmPayloads.StartResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.TakePowder;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

public final class RightsEnforcementGameTest {
	private static final AtomicInteger NEXT_ID = new AtomicInteger(9310);

	private record Setup(CivServer civ, int kingdomId, int otherId, Kingdom kingdom, Kingdom other, Village village,
			ServerPlayer ruler, ServerPlayer member, PlayerRef rulerRef, PlayerRef memberRef) {
	}

	private static Setup setup(GameTestHelper context) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		CivWorldState state = civ.state();
		int kingdomId = NEXT_ID.getAndAdd(2);
		int otherId = kingdomId + 1;
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		Pos centre = new Pos(base.getX(), base.getY(), base.getZ());
		Village village = new Village(kingdomId, "RightsTown", centre, 1L);
		village.treasury.deposit(10_000);
		village.stockpile.add(Goods.WOOD, 200);
		village.stockpile.add(Goods.POWDER, 20);
		Kingdom kingdom = new Kingdom(kingdomId);
		kingdom.name = "RightsRealm" + kingdomId;
		kingdom.rulerDecidesAlone = true;
		kingdom.villageIds.add(village.id);
		kingdom.capitalId = village.id;

		Village otherVillage = new Village(otherId, "OtherTown",
			new Pos(base.getX() + 200, base.getY(), base.getZ()), 2L);
		Kingdom other = new Kingdom(otherId);
		other.name = "OtherRealm" + otherId;
		other.villageIds.add(otherVillage.id);
		other.capitalId = otherVillage.id;

		ServerPlayer ruler = MockPlayers.make(context);
		ruler.setPos(base.getX(), base.getY(), base.getZ());
		ServerPlayer member = MockPlayers.make(context);
		member.setPos(base.getX(), base.getY(), base.getZ());
		PlayerRef rulerRef = new PlayerRef(ruler.getUUID());
		PlayerRef memberRef = new PlayerRef(member.getUUID());
		kingdom.rulers.add(rulerRef);
		state.villages.add(village);
		state.villages.add(otherVillage);
		state.kingdoms.add(kingdom);
		state.kingdoms.add(other);
		Roles.appoint(state, new Appointment(kingdom.id, memberRef, Role.MEMBER, Optional.empty()));
		return new Setup(civ, kingdomId, otherId, kingdom, other, village, ruler, member, rulerRef, memberRef);
	}

	private static void cleanup(GameTestHelper context, Setup s) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> v.id == s.kingdomId || v.id == s.otherId);
		state.kingdoms.removeIf(k -> k.id == s.kingdomId || k.id == s.otherId);
		state.military.appointments.removeIf(a -> a.kingdomId() == s.kingdomId || a.kingdomId() == s.otherId);
		state.military.armies.removeIf(a -> a.kingdomId == s.kingdomId || a.kingdomId == s.otherId);
		state.military.wars.removeIf(w -> w.attackers.contains(s.kingdomId) || w.defenders.contains(s.kingdomId));
		MockPlayers.leave(context.getLevel().getServer(), s.ruler);
		MockPlayers.leave(context.getLevel().getServer(), s.member);
	}

	@GameTest
	public void buildRightAllowedAndRefused(GameTestHelper context) {
		Setup s = setup(context);
		try {
			Optional<ActionResult> allowed = RealmRequests.setAutoGrowth(s.member, new SetAutoGrowth(true));
			context.assertTrue(allowed.isPresent() && allowed.get().ok(), "member with BUILD succeeds");
			context.assertTrue(s.village.autoGrowth, "autoGrowth changed when allowed");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.BUILD, false);
			s.village.autoGrowth = false;
			context.runAfterDelay(3, () -> {
				try {
					Optional<ActionResult> refused = RealmRequests.setAutoGrowth(s.member, new SetAutoGrowth(true));
					context.assertTrue(refused.isPresent() && !refused.get().ok(), "member without BUILD refused");
					context.assertTrue("civilizations.message.no_right".equals(refused.get().messageKey()), "tells why");
					context.assertFalse(s.village.autoGrowth, "refusal changes nothing");
					context.succeed();
				} finally {
					cleanup(context, s);
				}
			});
		} catch (RuntimeException e) {
			cleanup(context, s);
			throw e;
		}
	}

	@GameTest
	public void taxesRightAllowedAndRefused(GameTestHelper context) {
		Setup s = setup(context);
		try {
			double before = s.village.taxRate;
			Optional<ActionResult> refused = RealmRequests.setTaxRate(s.member, new SetTaxRate(2.0));
			context.assertTrue(refused.isPresent() && !refused.get().ok(), "member without TAXES refused");
			context.assertTrue("civilizations.message.no_right".equals(refused.get().messageKey()), "tells why");
			context.assertTrue(s.village.taxRate == before, "refusal changes nothing");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.TAXES, true);
			context.runAfterDelay(3, () -> {
				try {
					Optional<ActionResult> allowed = RealmRequests.setTaxRate(s.member, new SetTaxRate(2.0));
					context.assertTrue(allowed.isPresent() && allowed.get().ok(), "member with TAXES succeeds");
					context.assertTrue(s.village.taxRate == 2.0, "tax rate updated");
					context.succeed();
				} finally {
					cleanup(context, s);
				}
			});
		} catch (RuntimeException e) {
			cleanup(context, s);
			throw e;
		}
	}

	@GameTest
	public void researchRightAllowedAndRefused(GameTestHelper context) {
		Setup s = setup(context);
		try {
			Optional<ActionResult> refused = RealmRequests.startResearch(s.member, new StartResearch("nonexistent"));
			context.assertTrue(refused.isPresent() && !refused.get().ok(), "member without RESEARCH refused");
			context.assertTrue("civilizations.message.no_right".equals(refused.get().messageKey()), "tells why");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.RESEARCH, true);
			context.runAfterDelay(3, () -> {
				try {
					Optional<ActionResult> allowed = RealmRequests.startResearch(s.member, new StartResearch("nonexistent"));
					context.assertTrue(allowed.isPresent(), "member with RESEARCH passes right check");
					context.assertFalse("civilizations.message.no_right".equals(allowed.get().messageKey()),
						"reaches research logic");
					context.succeed();
				} finally {
					cleanup(context, s);
				}
			});
		} catch (RuntimeException e) {
			cleanup(context, s);
			throw e;
		}
	}

	@GameTest
	public void trainsRightAllowedAndRefused(GameTestHelper context) {
		Setup s = setup(context);
		try {
			Optional<ActionResult> refused = RailRequests.orderLine(s.member, new OrderLine(s.kingdomId, s.kingdomId));
			context.assertTrue(refused.isPresent() && !refused.get().ok(), "member without TRAINS refused");
			context.assertTrue("civilizations.message.no_right".equals(refused.get().messageKey()), "tells why");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.TRAINS, true);
			context.runAfterDelay(3, () -> {
				try {
					Optional<ActionResult> allowed = RailRequests.orderLine(s.member, new OrderLine(s.kingdomId, s.kingdomId));
					context.assertTrue(allowed.isPresent(), "member with TRAINS passes right check");
					context.assertFalse("civilizations.message.no_right".equals(allowed.get().messageKey()),
						"reaches rail logic");
					context.succeed();
				} finally {
					cleanup(context, s);
				}
			});
		} catch (RuntimeException e) {
			cleanup(context, s);
			throw e;
		}
	}

	@GameTest
	public void aMemberWithoutTheTrainsRightSetsNoStops(GameTestHelper context) {
		Setup s = setup(context);
		try {
			Optional<ActionResult> stops = RailRequests.setTrainStops(s.member, new SetTrainStops(1, List.of(1, 2)));
			context.assertTrue(stops.isPresent() && "civilizations.message.no_right".equals(stops.get().messageKey()),
				"a member without TRAINS sets no stops");
			context.succeed();
		} finally {
			cleanup(context, s);
		}
	}

	@GameTest
	public void suppliesRightAllowedAndRefused(GameTestHelper context) {
		Setup s = setup(context);
		try {
			long before = s.village.stockpile.count(Goods.POWDER);
			Optional<ActionResult> refused = RealmRequests.takePowder(s.member, new TakePowder(4));
			context.assertTrue(refused.isPresent() && !refused.get().ok(), "member without SUPPLIES refused");
			context.assertTrue("civilizations.message.no_right".equals(refused.get().messageKey()), "tells why");
			context.assertTrue(s.village.stockpile.count(Goods.POWDER) == before, "refusal changes nothing");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.SUPPLIES, true);
			context.runAfterDelay(3, () -> {
				try {
					Optional<ActionResult> allowed = RealmRequests.takePowder(s.member, new TakePowder(4));
					context.assertTrue(allowed.isPresent() && allowed.get().ok(), "member with SUPPLIES succeeds");
					context.assertTrue(s.village.stockpile.count(Goods.POWDER) == before - 4, "powder taken");
					context.succeed();
				} finally {
					cleanup(context, s);
				}
			});
		} catch (RuntimeException e) {
			cleanup(context, s);
			throw e;
		}
	}

	@GameTest
	public void recruitAndDiplomacyRightsAllowedAndRefused(GameTestHelper context) {
		Setup s = setup(context);
		try {
			var stack = s.member.createCommandSourceStack().withPermission(LevelBasedPermissionSet.GAMEMASTER);
			int armiesBefore = s.civ.state().military.armies.size();
			context.getLevel().getServer().getCommands().performPrefixedCommand(stack, "civ army create TestArmy");
			context.assertTrue(s.civ.state().military.armies.size() == armiesBefore,
				"recruit command refused without RECRUIT");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.RECRUIT, true);
			context.getLevel().getServer().getCommands().performPrefixedCommand(stack, "civ army create TestArmy");
			context.assertTrue(s.civ.state().military.armies.size() == armiesBefore + 1,
				"recruit command allowed with RECRUIT");

			context.getLevel().getServer().getCommands().performPrefixedCommand(
				stack, "civ war declare " + s.kingdomId + " " + s.otherId);
			context.assertFalse(Wars.atWar(s.civ.state(), s.kingdomId, s.otherId),
				"diplomacy command refused without DIPLOMACY");
			Rights.set(s.civ.state(), s.kingdom.id, s.rulerRef, Role.MEMBER, Right.DIPLOMACY, true);
			context.getLevel().getServer().getCommands().performPrefixedCommand(
				stack, "civ war declare " + s.kingdomId + " " + s.otherId);
			context.assertTrue(Wars.atWar(s.civ.state(), s.kingdomId, s.otherId),
				"diplomacy command allowed with DIPLOMACY");
			context.succeed();
		} finally {
			cleanup(context, s);
		}
	}
}
