package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Role;

public record Member(PlayerRef player, Role role, long lastSeenMillis) {
}
