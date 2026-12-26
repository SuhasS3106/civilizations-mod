package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

public final class SubmarineDiveGameTest {
	@GameTest(maxTicks = 60)
	public void submergedSubmarineBodySitsLowerThanSurface(GameTestHelper context) {
		ServerLevel level = context.getLevel();
		CivServer civ = CivServer.get(level.getServer());
		CivWorldState state = civ.state();
		UnitType subType = CivilizationsMod.MILITARY.catalog().units().stream()
			.filter(type -> type.movement().waterDepth() > 0
				&& type.ai().parameters().getOrDefault("hidden", 0.0) > 0)
			.findFirst()
			.orElseThrow();

		Vec3 place = context.absoluteVec(new Vec3(3.5, 2, 3.5));
		Craft craft = new Craft(98901, "Diver", subType.id(), 98901,
			CraftMotion.at(new Vec3d(place.x, place.y, place.z), 0));
		craft.crew.put("driver", new SoldierId(98901, 1));
		craft.seenUntil = state.lastTick + 5000;
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, level);

		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		double surfaceY = body.motion().position().y();
		craft.seenUntil = 0;

		context.runAfterDelay(20, () -> {
			try {
				double divedY = body.motion().position().y();
				context.assertTrue(divedY < surfaceY - 3.0,
					"submerged body should be lower: surface=" + surfaceY + " dived=" + divedY);
			} finally {
				state.military.crafts.remove(craft);
				body.discard();
			}
			context.succeed();
		});
	}
}
