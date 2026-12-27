package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Pay;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ArmyViews {
	public record SquadRow(int id, String name, String unitId, Domain domain, int count, double morale, String state,
			String order, List<String> slots, double ammunition, double fuel) {
	}

	public record ArmyRow(int id, String name, String leader, Vec3d place, List<SquadRow> squads, double payDays,
			double supplyDays, Optional<Vec3d> target, List<Vec3d> route, long marchTicks, boolean canOrder) {
	}

	public record SeenArmy(int kingdomId, Vec3d place, int roughSize, String unitId, long ageTicks) {
	}

	public record ArmiesPart(List<ArmyRow> own, List<SeenArmy> seen, List<ViewPart.ReportRow> reports) {
	}

	private ArmyViews() {
	}

	public static int roundSize(int exact) {
		return Math.max(5, ((exact + 2) / 5) * 5);
	}

	public static ArmiesPart of(CivWorldState state, MilitaryCatalog catalog, Kingdom kingdom, PlayerRef player,
			long tick) {
		List<ArmyRow> own = new ArrayList<>();
		double dailyPay = Math.max(1.0, Pay.dailyCost(state, kingdom.id));
		double payDays = WarChest.balance(state, kingdom.id) / dailyPay;
		for (Army army : state.military.armies) {
			if (army.kingdomId != kingdom.id) {
				continue;
			}
			Vec3d place = armyPlace(army);
			List<SquadRow> squads = new ArrayList<>(army.squads.size());
			for (Squad squad : army.squads) {
				Optional<UnitType> type = catalog.unit(squad.unitId);
				Domain domain = type.map(UnitType::domain).orElse(Domain.LAND);
				List<String> extra = type.map(t -> t.squad().orderSet()).orElse(List.of());
				double ammo = squad.members.stream().mapToInt(s -> s.ammunition).average().orElse(0);
				squads.add(new SquadRow(squad.id, squad.unitId, squad.unitId, domain, squad.members.size(),
					squad.morale, squad.report.state().name(), squad.order.type(), OrderSlots.slotsFor(extra), ammo, 1.0));
			}
			Optional<Vec3d> target = army.march == null ? Optional.empty()
				: Optional.of(army.march.legs().isEmpty() ? army.march.start() : army.march.legs().getLast().to());
			List<Vec3d> route = army.march == null ? List.of() : List.of(army.march.start(), target.orElse(army.march.start()));
			boolean canOrder = Roles.mayOrder(state, player, army);
			own.add(new ArmyRow(army.id, army.name, "", place, squads, payDays, 10.0, target, route, 0L, canOrder));
		}
		List<SeenArmy> seen = new ArrayList<>();
		for (Radar.Track track : state.military.radarTracks) {
			if (track.kingdomId() == kingdom.id) {
				long age = Math.max(0L, tick - track.seenTick());
				seen.add(new SeenArmy(track.craftId(), track.place(), roundSize(1), "", age));
			}
		}
		return new ArmiesPart(own, seen, reports(state, kingdom.id));
	}

	static List<ViewPart.ReportRow> reports(CivWorldState state, int kingdomId) {
		return state.military.records.savedReports.stream()
			.filter(report -> report.kingdomId() == kingdomId)
			.sorted(Comparator.comparingLong(WarRecords.SavedReport::tick).reversed())
			.map(report -> new ViewPart.ReportRow(report.tick() / Simulation.DAY_TICKS, report.winnerSide(),
				report.lossesA(), report.lossesB(), report.enemy()))
			.toList();
	}

	private static Vec3d armyPlace(Army army) {
		return army.squads.stream()
			.flatMap(s -> Battles.middle(s.members).stream())
			.findFirst()
			.orElse(army.march != null ? army.march.start() : Vec3d.ZERO);
	}
}
