package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.OutpostGround;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews.KnownLand;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;

final class LandSurvey {
	private LandSurvey() {
	}

	static boolean ready(CivServer civ, ServerLevel overworld, Pos pos) {
		boolean known = true;
		int radius = OutpostGround.SEARCH_RADIUS;
		for (int chunkX = (pos.x() - radius) >> 4; chunkX <= (pos.x() + radius) >> 4; chunkX++) {
			for (int chunkZ = (pos.z() - radius) >> 4; chunkZ <= (pos.z() + radius) >> 4; chunkZ++) {
				if (!civ.territory().isCached(chunkX, chunkZ)) {
					civ.territory().at(civ, overworld, chunkX, chunkZ);
					known = false;
				}
			}
		}
		return known && district(civ, overworld, pos)
			.map(district -> civ.territory().holderReady(civ, overworld, district.key()))
			.orElse(true);
	}

	static Optional<Territory.District> district(CivServer civ, ServerLevel overworld, Pos pos) {
		return civ.territory().at(civ, overworld, pos.x() >> 4, pos.z() >> 4);
	}

	static Optional<KnownLand> resourceLandAt(CivServer civ, ServerLevel overworld, Pos pos) {
		if (!ready(civ, overworld, pos)) {
			return Optional.empty();
		}
		return district(civ, overworld, pos)
			.filter(district -> district.resource() != null)
			.map(district -> new KnownLand(district, civ.territory().holder(civ, overworld, district.key()),
				pos.x(), pos.z()));
	}
}
