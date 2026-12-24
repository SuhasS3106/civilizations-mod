package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import java.util.Optional;

public record KingView(Optional<Pos> flagSpot, SimConfig config) {
}
