package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.AirPayloads.AirOrder;
import io.github.suhass3106.civilizations.network.AirPayloads.BringUp;
import io.github.suhass3106.civilizations.network.AirPayloads.Order;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.Rights;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Hangar;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

public final class AirRequestsGameTest {
	private static final class Fleet {
		final GameTestHelper h;
		final CivWorldState state;
		final ServerPlayer king;
		final Kingdom own;
		final Kingdom other;
		final Village target;
		final Craft bomber;

		Fleet(GameTestHelper h, int id) {
			this.h = h;
			state = CivServer.get(h.getLevel().getServer()).state();
			king = MockPlayers.make(h);
			BlockPos base = h.absolutePos(new BlockPos(4, 1, 4)).offset(0, 0, 5000);
			Village home = new Village(id, "Home " + id, Positions.toPos(base), 1L);
			target = new Village(id + 1, "Target " + id, Positions.toPos(base.offset(0, 0, 400)), 1L);
			own = TestKingdoms.ruled(state, home, new PlayerRef(king.getUUID()));
			other = TestKingdoms.npc(state, target);
			CraftMotion motion = CraftMotion.at(new Vec3d(base.getX(), base.getY(), base.getZ()), 0);
			Craft ship = new Craft(state.military.newId(), "Carrier", "civilizations:aircraft_carrier", own.id, motion);
			ship.crew.put("driver", new SoldierId(id, 1));
			ship.fuel = 5000;
			ship.lightAmmunition = 200;
			ship.heavyAmmunition = 100;
			bomber = new Craft(state.military.newId(), "Bomber", "civilizations:bomber", own.id, motion);
			state.military.crafts.add(ship);
			state.military.crafts.add(bomber);
			Hangar.of(state, CivilizationsMod.MILITARY.catalog(), ship).store(bomber);
			TestCleanup.onFinish(h, () -> {
				state.military.crafts.remove(bomber);
				state.military.crafts.remove(ship);
				Wars.between(state, own.id, other.id).ifPresent(war -> Wars.end(state, war.id));
				TestKingdoms.remove(state, home);
				TestKingdoms.remove(state, target);
			});
		}

		void war() {
			Wars.declare(state, own, other, "test", 0);
		}

		Optional<ActionResult> order(Order order, boolean hasTarget) {
			Vec3d place = new Vec3d(target.centre.x(), 0, target.centre.z());
			return AirRequests.order(king, new AirOrder(bomber.id, order, hasTarget ? Optional.of(place) : Optional.empty()));
		}

		void expect(Optional<ActionResult> answer, boolean ok, String key) {
			h.assertTrue(answer.isPresent(), "no answer");
			h.assertValueEqual(answer.get().messageKey(), key, "message");
			h.assertValueEqual(answer.get().ok(), ok, "accepted");
		}
	}

	@GameTest
	public void aStrikeNeedsATarget(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_001);
		fleet.war();
		fleet.expect(fleet.order(Order.STRIKE, false), false, "civilizations.air.needs_target");
		h.assertTrue(fleet.bomber.mission == null, "the bomber starts without a target");
		h.succeed();
	}

	@GameTest
	public void aStrikeOnAnEnemyStarts(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_011);
		fleet.war();
		fleet.expect(fleet.order(Order.STRIKE, true), true, "civilizations.air.given.strike");
		h.assertTrue(fleet.bomber.mission != null && fleet.bomber.mission.kind() == Kind.STRIKE, "no strike");
		h.succeed();
	}

	@GameTest
	public void aStrikeOnAFriendIsRefused(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_021);
		fleet.expect(fleet.order(Order.STRIKE, true), false, "civilizations.flight.refused.no_war");
		h.assertTrue(fleet.bomber.mission == null, "the bomber attacks a friend");
		h.succeed();
	}

	@GameTest
	public void returnEndsAMission(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_031);
		fleet.war();
		h.startSequence()
			.thenExecute(() -> {
				fleet.expect(fleet.order(Order.STRIKE, true), true, "civilizations.air.given.strike");
				fleet.bomber.mission = fleet.bomber.mission.now(Manoeuvre.CRUISE);
			})
			.thenIdle(5)
			.thenExecute(() -> {
				fleet.expect(fleet.order(Order.RETURN, false), true, "civilizations.air.recall.comes_back");
				h.assertTrue(fleet.bomber.mission.manoeuvre().comesBack(), "the bomber does not come back");
			})
			.thenSucceed();
	}

	@GameTest
	public void withoutTheRightNoOrder(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_041);
		fleet.war();
		PlayerRef member = new PlayerRef(fleet.king.getUUID());
		PlayerRef ruler = new PlayerRef(UUID.randomUUID());
		fleet.own.rulers.clear();
		fleet.own.rulers.add(ruler);
		Roles.appoint(fleet.state, new Appointment(fleet.own.id, member, Role.MEMBER, Optional.empty()));
		Rights.set(fleet.state, fleet.own.id, ruler, Role.MEMBER, Right.ORDER_ALL, false);
		fleet.expect(fleet.order(Order.STRIKE, true), false, "civilizations.message.no_right");
		h.assertTrue(fleet.bomber.mission == null, "the bomber starts without the right");
		h.succeed();
	}

	@GameTest
	public void aPlaneThatAPlayerFliesTakesNoOrder(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_051);
		fleet.war();
		fleet.bomber.steered = true;
		fleet.expect(fleet.order(Order.STRIKE, true), false, "civilizations.flight.refused.busy");
		h.assertTrue(fleet.bomber.mission == null, "the bomber leaves its pilot");
		h.succeed();
	}

	@GameTest
	public void anAircraftOfAnOtherKingdomTakesNoOrder(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_061);
		fleet.war();
		fleet.bomber.kingdomId = fleet.other.id;
		fleet.expect(fleet.order(Order.STRIKE, true), false, "civilizations.air.no_aircraft");
		h.succeed();
	}

	@GameTest
	public void theLiftBringsAnAircraftToTheDeck(GameTestHelper h) {
		Fleet fleet = new Fleet(h, 50_071);
		fleet.bomber.stowed = true;
		fleet.bomber.deckPlace = null;
		fleet.expect(AirRequests.bringUp(fleet.king, new BringUp(fleet.bomber.id)), true, "civilizations.air.on_deck");
		h.assertFalse(fleet.bomber.stowed, "the bomber stays below deck");
		h.succeed();
	}
}
