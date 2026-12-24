package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.PlayerRef;
import java.util.Optional;

public record Appointment(int kingdomId, PlayerRef player, Role role, Optional<Integer> armyId) {
}
