package io.github.suhass3106.civilizations.sim;

import java.util.Optional;

public record FlagSite(int id, int x, int z, int villageId, Optional<PlayerRef> planter, boolean settled) {
	public FlagSite settle() {
		return new FlagSite(id, x, z, villageId, planter, true);
	}
}
