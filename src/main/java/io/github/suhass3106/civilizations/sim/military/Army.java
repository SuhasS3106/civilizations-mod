package io.github.suhass3106.civilizations.sim.military;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Army {
	public static final String NO_STRATEGY = "";

	public final int id;
	public final int kingdomId;
	public String name;
	public Integer homeVillageId;
	public SoldierId general;
	public final List<Squad> squads = new ArrayList<>();
	public String strategyId = NO_STRATEGY;
	public double supplyDays = 1;
	public boolean garrison;

	public Army(int id, int kingdomId, String name) {
		this.id = id;
		this.kingdomId = kingdomId;
		this.name = name;
	}

	public Army copy() {
		Army a = new Army(id, kingdomId, name);
		a.homeVillageId = homeVillageId;
		a.general = general;
		squads.forEach(s -> a.squads.add(s.copy()));
		a.strategyId = strategyId;
		a.supplyDays = supplyDays;
		a.garrison = garrison;
		return a;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Army a
			&& id == a.id
			&& kingdomId == a.kingdomId
			&& name.equals(a.name)
			&& Objects.equals(homeVillageId, a.homeVillageId)
			&& Objects.equals(general, a.general)
			&& squads.equals(a.squads)
			&& strategyId.equals(a.strategyId)
			&& supplyDays == a.supplyDays
			&& garrison == a.garrison;
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, kingdomId, name, homeVillageId, general, squads, strategyId, supplyDays, garrison);
	}
}
