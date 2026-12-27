package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.Vec3;

public final class CrashGameTest {
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);

	private static final class Empty {
		final GameTestHelper h;
		final CivServer civ;
		final Craft craft;
		CraftBody body;

		Empty(GameTestHelper h, String unit) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			UnitType type = CivilizationsMod.MILITARY.catalog().unit("civilizations:" + unit).orElseThrow();
			Vec3 at = h.absoluteVec(PLACE);
			craft = DebugCraft.give(civ.state(), type, Optional.empty(), CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
			TestCleanup.onFinish(h, () -> {
				civ.state().military.crafts.remove(craft);
				civ.state().military.records.wrecks.removeIf(wreck -> wreck.id() == craft.id);
				civ.craftBodies().update(civ, h.getLevel());
			});
			BlockPos centre = BlockPos.containing(at);
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					ForcedChunks.force(h.getLevel(), (centre.getX() >> 4) + x, (centre.getZ() >> 4) + z);
				}
			}
		}

		void appear() {
			Vec3d at = craft.motion.position();
			h.assertTrue(h.getLevel().isPositionEntityTicking(BlockPos.containing(at.x(), at.y(), at.z())),
				"the chunk is not active");
			civ.craftBodies().update(civ, h.getLevel());
			body = civ.craftBodies().body(craft.id).orElseThrow();
		}

		void lift(double blocks) {
			body.moveTo(CraftMotion.at(body.motion().position().add(new Vec3d(0, blocks, 0)), 0));
			craft.motion = body.motion();
		}

		boolean isRecorded() {
			return civ.state().military.crafts.contains(craft);
		}

		boolean leavesAWreck() {
			return civ.state().military.records.wrecks.stream().anyMatch(wreck -> wreck.id() == craft.id);
		}
	}

	@GameTest(maxTicks = 300)
	public void helicopterWithoutAPilotCrashesAndLeavesAWreck(GameTestHelper h) {
		Empty helicopter = new Empty(h, "helicopter");
		h.startSequence().thenWaitUntil(helicopter::appear).thenExecute(() -> helicopter.lift(40))
			.thenExecuteAfter(20, () -> {
				h.assertFalse(helicopter.body.isRemoved(), "the helicopter goes away at once");
				h.assertTrue(helicopter.body.isInTheAir(), "the helicopter is on the ground at once");
			})
			.thenWaitUntil(() -> h.assertFalse(helicopter.isRecorded(), "the helicopter still exists"))
			.thenExecute(() -> {
				h.assertTrue(helicopter.body.isRemoved(), "the body is still there");
				h.assertTrue(helicopter.leavesAWreck(), "there is no wreck");
			}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void parkedAircraftStays(GameTestHelper h) {
		Empty fighter = new Empty(h, "fighter");
		Vec3[] before = new Vec3[1];
		h.startSequence().thenWaitUntil(fighter::appear).thenExecuteAfter(1, () -> before[0] = fighter.body.position())
			.thenExecuteAfter(40, () -> {
				h.assertTrue(fighter.isRecorded() && !fighter.body.isRemoved(), "the fighter is gone");
				h.assertTrue(fighter.body.position().equals(before[0]), "the fighter moved");
			}).thenSucceed();
	}

	@GameTest
	public void harderHitsHaveMorePower(GameTestHelper h) {
		h.assertValueEqual(Crash.power(9, 0.2), 0F, "soft landing");
		h.assertTrue(Crash.power(9, 1.5) > Crash.power(9, 0.5), "a faster crash is not stronger");
		h.assertTrue(Crash.power(20, 0.5) > Crash.power(9, 0.5), "a larger aircraft is not stronger");
		h.assertValueEqual(Crash.power(60, 5), 6F, "most power");
		h.succeed();
	}
}
