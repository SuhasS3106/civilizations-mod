package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import io.github.suhass3106.civilizations.sim.military.siege.Gate;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.type.Blast;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class SiegeCraftGameTest {
	private static final int FAR = 5000;
	private static final int TICKS_BETWEEN_HITS = 20;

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
	public void playersWithoutAKingdomFightWithDebugJets(GameTestHelper h) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		Vec3 base = Vec3.atBottomCenterOf(h.absolutePos(new BlockPos(4, 1, 4)));
		UnitType type = CivilizationsMod.MILITARY.catalog().unit("civilizations:jet_fighter").orElseThrow();
		Craft own = DebugCraft.give(civ.state(), type, Optional.empty(),
			CraftMotion.at(new Vec3d(base.x, base.y, base.z), 0));
		Craft other = DebugCraft.give(civ.state(), type, Optional.empty(),
			CraftMotion.at(new Vec3d(base.x, base.y, base.z + 14), 0));
		ServerPlayer pilot = MockPlayers.make(h);
		TestCleanup.onFinish(h, () -> {
			pilot.stopRiding();
			civ.state().military.crafts.removeAll(List.of(own, other));
			civ.craftBodies().update(civ, h.getLevel());
			pilot.discard();
		});
		List<BlockPos> places = List.of(BlockPos.containing(base), BlockPos.containing(base.add(0, 0, 14)));
		places.forEach(place -> ForcedChunks.force(h.getLevel(), place.getX() >> 4, place.getZ() >> 4));
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(places.stream().allMatch(h.getLevel()::isPositionEntityTicking),
				"the jets are not in active chunks"))
			.thenExecute(() -> fightWithoutAKingdom(h, civ, pilot, own, other))
			.thenSucceed();
	}

	private static void fightWithoutAKingdom(GameTestHelper h, CivServer civ, ServerPlayer pilot, Craft own, Craft other) {
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(own.id).orElseThrow();
		CraftBody target = civ.craftBodies().body(other.id).orElseThrow();
		h.assertTrue(CraftBodies.mayBoard(pilot, body), "a player without a kingdom boards");
		pilot.startRiding(body, true, true);
		body.positionRider(pilot);
		h.assertTrue(CraftGuns.fire(pilot, body.getId(), Trigger.HOLD), "the gun does not fire");
		h.assertTrue(CraftGuns.fire(pilot, body.getId(), Trigger.SECOND), "no missile");
		WeaponType missile = CivilizationsMod.MILITARY.catalog().weapon("civilizations:guided_missile").orElseThrow();
		h.assertTrue(new GunTargets(h.getLevel(), own, body).followed(missile,
			target.position().add(0, target.shape().height() / 2, 0)).filter(other::equals).isPresent(), "no lock");
		h.assertFalse(body.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(pilot), 50),
			"the pilot damages the own jet");
		for (int hit = 0; hit < 500 && !target.isRemoved(); hit++) {
			target.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(pilot), 50);
			CraftParts.rest(other, TICKS_BETWEEN_HITS);
		}
		h.assertTrue(target.isRemoved(), "the other jet is not destroyed");
	}

	@GameTest(maxTicks = 300)
	public void pilotFiresTheGunAndTheMissilesOfAJet(GameTestHelper h) {
		Site site = new Site(h, 9961, "civilizations:jet_fighter");
		site.craft.lightAmmunition = 120;
		Mob husk = EntityTypes.HUSK.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
		Vec3 ahead = new Vec3(0.66, 1.2, 6.5);
		Vec3 start = site.body().position().add(ahead);
		husk.setPos(start);
		husk.setNoAi(true);
		husk.setNoGravity(true);
		h.getLevel().addFreshEntity(husk);
		TestCleanup.onFinish(h, husk::discard);
		BlockPos place = BlockPos.containing(start);
		ForcedChunks.force(h.getLevel(), place.getX() >> 4, place.getZ() >> 4);
		float whole = husk.getHealth();
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(h.getLevel().isPositionEntityTicking(place), "the husk is not in an active chunk"))
			.thenExecute(() -> {
				CraftBody body = site.body();
				site.player.startRiding(body, true, true);
				body.positionRider(site.player);
				husk.setPos(body.position().add(ahead));
				site.player.lookAt(EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
				h.assertFalse(CraftGuns.fire(site.player, body.getId(), Trigger.CLICK), "a click fires a missile");
				h.assertTrue(CraftGuns.fire(site.player, body.getId(), Trigger.HOLD), "the gun does not fire");
				h.assertFalse(CraftGuns.fire(site.player, body.getId(), Trigger.HOLD), "the gun has no interval");
				h.assertValueEqual(site.craft.lightAmmunition, 119, "rounds of the gun");
				h.assertValueEqual(site.craft.heavyAmmunition, 40, "missiles after the gun");
			})
			.thenWaitUntil(() -> h.assertTrue(husk.getHealth() < whole, "the bullet does not hit"))
			.thenExecute(() -> {
				h.assertTrue(CraftGuns.fire(site.player, site.body().getId(), Trigger.SECOND), "no missile");
				h.assertValueEqual(site.craft.heavyAmmunition, 36, "missiles after a missile");
			})
			.thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void driverFiresTheMachineGunOfATank(GameTestHelper h) {
		Site site = new Site(h, 9963, "civilizations:tank");
		site.craft.lightAmmunition = 200;
		Mob husk = EntityTypes.HUSK.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
		Vec3 ahead = new Vec3(0, 0, 6.5);
		Vec3 start = site.body().position().add(ahead);
		husk.setPos(start);
		husk.setNoAi(true);
		husk.setNoGravity(true);
		h.getLevel().addFreshEntity(husk);
		TestCleanup.onFinish(h, husk::discard);
		BlockPos place = BlockPos.containing(start);
		ForcedChunks.force(h.getLevel(), place.getX() >> 4, place.getZ() >> 4);
		float whole = husk.getHealth();
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(h.getLevel().isPositionEntityTicking(place), "the husk is not in an active chunk"))
			.thenExecute(() -> {
				CraftBody body = site.body();
				site.player.startRiding(body, true, true);
				body.positionRider(site.player);
				husk.setPos(body.position().add(ahead));
				site.player.lookAt(EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
				h.assertFalse(CraftGuns.fire(site.player, body.getId(), Trigger.HOLD), "the left button holds the gun");
				h.assertTrue(CraftGuns.fire(site.player, body.getId(), Trigger.SECOND), "the gun does not fire");
				h.assertValueEqual(site.craft.lightAmmunition, 199, "rounds of the gun");
				h.assertValueEqual(site.craft.heavyAmmunition, 40, "shells after the gun");
			})
			.thenWaitUntil(() -> h.assertTrue(husk.getHealth() < whole, "the bullet does not hit"))
			.thenSucceed();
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
