package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record PlacedTemplate(Map<Pos, String> blocks, Set<Pos> footprint, Pos entrance, Optional<Pos> ledger) {
}
