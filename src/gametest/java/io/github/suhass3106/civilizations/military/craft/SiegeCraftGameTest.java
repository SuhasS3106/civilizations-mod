package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class SiegeCraftGameTest {
	private static final int FAR = 5000;

	private static final class Site {
		final GameTestHelper h;
		final CivServer civ;
		final CivWorldState state;
		final Village town;
		final Kingdom defender;
		final Kingdom attacker;
		final ServerPlayer player;
		final Craft craft;

		Site(GameTestHelper h, int villageId, String unit) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			state = civ.state();
			BlockPos base = h.absolutePos(new BlockPos(4, 1, 4));
			player = MockPlayers.make(h);
			player.setPos(Vec3.atBottomCenterOf(base));
			town = new Village(villageId, "Walled " + villageId, Positions.toPos(base.offset(0, 0, FAR)), 1L);
			Village enemyTown = new Village(villageId + 1, "Camp " + villageId, Positions.toPos(base.offset(0, 0, 2 * FAR)), 1L);
			defender = TestKingdoms.npc(state, town);
			attacker = TestKingdoms.ruled(state, enemyTown, new PlayerRef(player.getUUID()));
			Vec3 at = Vec3.atBottomCenterOf(base);
			craft = new Craft(state.military.newId(), unit, unit, attacker.id, CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
			craft.crew.put("driver", new SoldierId(villageId + 1, 1));
			craft.crew.put("gunner", new SoldierId(villageId + 1, 2));
			craft.heavyAmmunition = 40;
			state.military.crafts.add(craft);
			TestCleanup.onFinish(h, () -> {
				player.stopRiding();
				state.military.crafts.remove(craft);
				civ.craftBodies().update(civ, h.getLevel());
				Wars.between(state, attacker.id, defender.id).ifPresent(war -> Wars.end(state, war.id));
				Gates.of(state, town.id).forEach(gate -> Gates.remove(state, gate.id()));
				TestKingdoms.remove(state, town);
				TestKingdoms.remove(state, enemyTown);
				player.discard();
			});
		}

		void war() {
			Wars.declare(state, attacker, defender, "test", 0);
		}

		CraftBody body() {
			civ.craftBodies().update(civ, h.getLevel());
			return civ.craftBodies().body(craft.id).orElseThrow();
		}

		int gateAt(int distance) {
			Pos corner = Positions.toPos(body().blockPosition()).offset(0, 0, distance);
			return Gates.place(state, town.id, corner, true, 2, 3).orElseThrow().id();
		}

		Gate gate(int id) {
			return Gates.of(state, town.id).stream().filter(gate -> gate.id() == id).findFirst().orElseThrow();
		}
	}

	@GameTest
	public void aCraftRecordNearAPlayerHasABody(GameTestHelper h) {
		Site site = new Site(h, 9951, "civilizations:ram");
		CraftBody body = site.body();
		h.assertValueEqual(body.shape().model(), "civilizations:ram", "model");
		h.assertTrue(site.craft.bodied, "the record knows its body");
		site.state.military.crafts.remove(site.craft);
		site.civ.craftBodies().update(site.civ, h.getLevel());
		h.assertTrue(body.isRemoved(), "the body goes with its record");
		h.succeed();
	}

	@GameTest
	public void aRamHitsOnlyTheEnemyGateInReach(GameTestHelper h) {
		Site site = new Site(h, 9953, "civilizations:ram");
		CraftBody body = site.body();
		int near = site.gateAt(5);
		int far = site.gateAt(30);
		site.player.startRiding(body, true, true);
		h.assertFalse(CraftGuns.fire(site.player, body.getId()), "a ram works without a war");
		site.war();
		h.assertTrue(CraftGuns.fire(site.player, body.getId()), "the ram does not hit");
		h.assertValueEqual(site.gate(near).lost(), 40.0, "damage of the near gate");
		h.assertValueEqual(site.gate(far).lost(), 0.0, "damage of the far gate");
		h.assertFalse(CraftGuns.fire(site.player, body.getId()), "the ram needs time between two hits");
		h.succeed();
	}

	@GameTest
	public void ramBreaksTheGateOfAKing(GameTestHelper h) {
		Site site = new Site(h, 9959, "civilizations:ram");
		CraftBody body = site.body();
		Pos origin = Positions.toPos(body.blockPosition()).offset(-4, -1, 4);
		Gate gate = Gates.placeInGatehouse(site.state, site.town.id,
			site.civ.templates().get("civilizations:gate/level_1", 0).orElseThrow().at(origin), origin.y(), true).orElseThrow();
		Gates.damage(site.state, gate.id(), gate.full() - 40);
		site.player.startRiding(body, true, true);
		site.war();
		h.assertFalse(site.gate(gate.id()).broken(), "broken before the hit");
		h.assertTrue(CraftGuns.fire(site.player, body.getId()), "the ram does not hit");
		h.assertTrue(site.gate(gate.id()).broken(), "the gate still stands");
		h.succeed();
	}

	@GameTest
	public void onlyItsKingdomCanUseACraft(GameTestHelper h) {
		Site site = new Site(h, 9955, "civilizations:catapult");
		CraftBody body = site.body();
		ServerPlayer stranger = MockPlayers.make(h);
		TestCleanup.onFinish(h, stranger::discard);
		h.assertTrue(CraftBodies.mayBoard(site.player, body), "the owner cannot board");
		h.assertFalse(CraftBodies.mayBoard(stranger, body), "a stranger boards");
		h.succeed();
	}

	@GameTest(maxTicks = 300)
	public void aCatapultStoneDamagesAGate(GameTestHelper h) {
		Site site = new Site(h, 9957, "civilizations:catapult");
		site.war();
		int id = site.gateAt(20);
		Vec3d middle = site.gate(id).middle();
		Vec3 target = new Vec3(middle.x(), middle.y(), middle.z());
		BlockPos place = BlockPos.containing(target);
		ForcedChunks.force(h.getLevel(), place.getX() >> 4, place.getZ() >> 4);
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(h.getLevel().isPositionEntityTicking(place), "the gate is not in an active chunk"))
			.thenExecute(() -> StoneProjectile.launch(h.getLevel(), target.add(0, 6, 0), target, new Blast(2.5, 2, 8),
				site.body()))
			.thenWaitUntil(() -> h.assertTrue(site.gate(id).lost() > 0, "the stone did not hit the gate"))
			.thenSucceed();
	}
}
