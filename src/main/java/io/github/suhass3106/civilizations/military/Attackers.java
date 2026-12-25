package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class Attackers {
	private Attackers() {
	}

	public static OptionalInt kingdom(CivWorldState state, Entity attacker) {
		return switch (attacker) {
			case ServerPlayer player -> Roles.kingdomOf(state, new PlayerRef(player.getUUID())).stream()
				.mapToInt(kingdom -> kingdom.id).findFirst();
			case CraftBody body -> body.craftId().flatMap(id -> Crew.craft(state, id)).stream()
				.mapToInt(craft -> craft.kingdomId).findFirst();
			case null -> OptionalInt.empty();
			default -> BodySides.kingdom(state, attacker);
		};
	}
}
