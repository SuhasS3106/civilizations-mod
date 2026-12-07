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

	public Kingdom(int id) {
		this.id = id;
	}

	public Kingdom copy() {
		Kingdom k = new Kingdom(id);
		k.rulers.addAll(rulers);
		k.governance = governance;
		k.era = era;
		k.villageIds.addAll(villageIds);
		return k;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Kingdom k
			&& id == k.id
			&& rulers.equals(k.rulers)
			&& governance.equals(k.governance)
			&& era.equals(k.era)
			&& villageIds.equals(k.villageIds);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, rulers, governance, era, villageIds);
	}
}
