package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;

public interface PlayerPlaces {
	PlayerPlaces NOBODY = player -> Optional.empty();

	Optional<Vec3d> of(PlayerRef player);

	default boolean isOnline(PlayerRef player) {
		return of(player).isPresent();
	}
}
