package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.Comparator;
import java.util.Optional;

public final class RailProgress {
	private RailProgress() {
	}

	public static void assign(Village village, RailEdge edge, RailSettings settings) {
		village.citizens.stream()
			.filter(Citizen::townBuilder)
			.sorted(Comparator.comparingInt(c -> c.id))
			.limit(settings.buildersPerEdge())
			.forEach(c -> c.railEdgeId = edge.id);
	}

	public static void assignMissing(CivWorldState state, RailSettings settings) {
		for (RailEdge edge : state.rail.edges) {
			if (edge.isUnderWork()) {
				Villages.byId(state, edge.ownerVillageId)
					.filter(village -> village.citizens.stream().noneMatch(c -> isBuilderOf(c, edge)))
					.ifPresent(village -> assign(village, edge, settings));
			}
		}
	}

	private static boolean isBuilderOf(Citizen citizen, RailEdge edge) {
		return citizen.livingAdult() && citizen.job == Job.BUILDER && citizen.railEdgeId != null
			&& citizen.railEdgeId == edge.id;
	}

	public static void step(CivWorldState state, Village village, double labourPerBuilder, RailSettings settings) {
		for (Citizen citizen : village.citizens) {
			if (!citizen.railBuilder()) {
				continue;
			}
			Optional<RailEdge> found = state.rail.edge(citizen.railEdgeId)
				.filter(RailEdge::isUnderWork);
			if (found.isEmpty()) {
				continue;
			}
			RailEdge edge = found.get();
			double length = edge.lengthToBuild();
			int newTracks = edge.laying > 0 ? edge.laying : edge.tracks;
			edge.builtDistance = Math.min(length,
				edge.builtDistance + labourPerBuilder / (settings.labourPerBlock() * newTracks));
			if (edge.builtDistance >= length) {
				edge.builtDistance = edge.length();
				edge.status = EdgeStatus.ACTIVE;
				edge.laying = 0;
			}
		}
	}

	public static void release(CivWorldState state) {
		for (Village village : state.villages) {
			for (Citizen citizen : village.citizens) {
				if (citizen.railEdgeId == null) {
					continue;
				}
				boolean building = state.rail.edge(citizen.railEdgeId)
					.filter(RailEdge::isUnderWork)
					.isPresent();
				if (!building) {
					citizen.railEdgeId = null;
				}
			}
		}
	}
}
