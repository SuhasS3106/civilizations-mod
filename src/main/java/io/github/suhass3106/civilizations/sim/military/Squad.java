package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.military.air.Fall;
import io.github.suhass3106.civilizations.sim.military.mind.Suppression;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class Squad {
	public static final int MAX_SOLDIERS = 12;
	public static final double FULL_MORALE = 100;

	public final int id;
	public String unitId;
	public final List<Soldier> members = new ArrayList<>();
	public final List<Integer> crafts = new ArrayList<>();
	public SoldierId leader;
	public Order order;
	public SquadReport report = SquadReport.IN_POSITION;
	public double morale = FULL_MORALE;
	public double fatigue;
	public String formation = Order.NO_FORMATION;
	public boolean strict;
	public boolean inactive;
	public int unpaidDays;
	public Suppression suppression = Suppression.NONE;
	public boolean aboard;
	public boolean rides;
	public Fall fall;

	public Squad(int id, String unitId, Order order) {
		this.id = id;
		this.unitId = unitId;
		this.order = order;
	}

	public Optional<Soldier> member(SoldierId soldier) {
		return members.stream().filter(m -> m.id.equals(soldier)).findFirst();
	}

	public boolean broken() {
		return members.stream().anyMatch(m -> m.state == SoldierState.BROKEN)
			&& members.stream().noneMatch(m -> m.state == SoldierState.READY);
	}

	public boolean falls() {
		return fall != null && !fall.landed();
	}

	public Squad copy() {
		Squad s = new Squad(id, unitId, order);
		members.forEach(m -> s.members.add(m.copy()));
		s.crafts.addAll(crafts);
		s.leader = leader;
		s.report = report;
		s.morale = morale;
		s.fatigue = fatigue;
		s.formation = formation;
		s.strict = strict;
		s.inactive = inactive;
		s.unpaidDays = unpaidDays;
		s.suppression = suppression;
		s.aboard = aboard;
		s.rides = rides;
		s.fall = fall;
		return s;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Squad s
			&& id == s.id
			&& unitId.equals(s.unitId)
			&& members.equals(s.members)
			&& crafts.equals(s.crafts)
			&& Objects.equals(leader, s.leader)
			&& order.equals(s.order)
			&& report.equals(s.report)
			&& morale == s.morale
			&& fatigue == s.fatigue
			&& formation.equals(s.formation)
			&& strict == s.strict
			&& inactive == s.inactive
			&& unpaidDays == s.unpaidDays
			&& suppression.equals(s.suppression)
			&& Objects.equals(fall, s.fall);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, unitId, members, crafts, leader, order, report, morale, fatigue, formation, strict,
			inactive, unpaidDays, suppression, fall);
	}
}
