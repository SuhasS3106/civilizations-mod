package io.github.suhass3106.civilizations.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Kingdom {
	public final int id;
	public final List<PlayerRef> rulers = new ArrayList<>();
	public String governance = "monarchy";
	public String era = "medieval";
	public final List<Integer> villageIds = new ArrayList<>();
	public String name = "";
	public int colour;
	public Integer npcKingId;
	public int capitalId;
	public String siteCell;

	public Kingdom(int id) {
		this.id = id;
	}

	public boolean playerRuled() {
		return !rulers.isEmpty();
	}

	public Kingdom copy() {
		Kingdom k = new Kingdom(id);
		k.rulers.addAll(rulers);
		k.governance = governance;
		k.era = era;
		k.villageIds.addAll(villageIds);
		k.name = name;
		k.colour = colour;
		k.npcKingId = npcKingId;
		k.capitalId = capitalId;
		k.siteCell = siteCell;
		return k;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Kingdom k
			&& id == k.id
			&& rulers.equals(k.rulers)
			&& governance.equals(k.governance)
			&& era.equals(k.era)
			&& villageIds.equals(k.villageIds)
			&& name.equals(k.name)
			&& colour == k.colour
			&& Objects.equals(npcKingId, k.npcKingId)
			&& capitalId == k.capitalId
			&& Objects.equals(siteCell, k.siteCell);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, rulers, governance, era, villageIds, name, colour, npcKingId, capitalId, siteCell);
	}
}
