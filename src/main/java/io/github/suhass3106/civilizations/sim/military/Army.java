package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.tactic.Tactic;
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
	public long hungryTicks;
	public long netherWaitTicks;
	public March march;
	public Tactic tactic;
	public Landing landing;
	public boolean bodied;
	public boolean waitsAtSea;

	public Army(int id, int kingdomId, String name) {
		this.id = id;
		this.kingdomId = kingdomId;
		this.name = name;
	}

	public boolean has(Craft craft) {
		return squads.stream().anyMatch(squad -> squad.crafts.contains(craft.id));
	}

	public boolean isAboard() {
		return march != null && march.isAboard();
	}

	public boolean isInTheAir() {
		return landing == null && squads.stream().anyMatch(squad -> squad.aboard || squad.fall != null);
	}

	public Army copy() {
		Army a = new Army(id, kingdomId, name);
		a.homeVillageId = homeVillageId;
		a.general = general;
		squads.forEach(s -> a.squads.add(s.copy()));
		a.strategyId = strategyId;
		a.supplyDays = supplyDays;
		a.garrison = garrison;
		a.hungryTicks = hungryTicks;
		a.netherWaitTicks = netherWaitTicks;
		a.march = march;
		a.tactic = tactic;
		a.landing = landing;
		a.bodied = bodied;
		a.waitsAtSea = waitsAtSea;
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
			&& garrison == a.garrison
			&& hungryTicks == a.hungryTicks
			&& netherWaitTicks == a.netherWaitTicks
			&& Objects.equals(march, a.march)
			&& Objects.equals(tactic, a.tactic)
			&& Objects.equals(landing, a.landing);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, kingdomId, name, homeVillageId, general, squads, strategyId, supplyDays, garrison,
			hungryTicks, netherWaitTicks, march, tactic, landing);
	}
}
