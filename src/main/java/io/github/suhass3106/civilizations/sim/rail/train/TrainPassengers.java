package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class TrainPassengers {
	private static final List<Job> JOBS = List.of(Job.BUILDER, Job.FARMER, Job.TRADER);

	private TrainPassengers() {
	}

	public static int board(Village origin, Village destination, TrainState train, RailSettings settings) {
		List<Citizen> movers = origin.citizens.stream()
			.filter(c -> c.livingAdult() && (c.job == Job.IDLE || c.homeBuildingId == null))
			.sorted(Comparator.comparingInt(c -> c.id))
			.toList();
		long seats = train.count(CarKind.COACH) * settings.coachSeats() - train.passengers.size();
		long count = Math.max(0, Math.min(Math.min(movers.size(), seats),
			Math.min(DailyStep.freeBeds(destination), freeJobs(destination))));
		for (Citizen citizen : movers.subList(0, (int) count)) {
			origin.citizens.remove(citizen);
			train.passengers.add(new Passenger(origin.id, citizen));
		}
		return (int) count;
	}

	public static long freeJobs(Village village) {
		long open = 0;
		for (Job job : JOBS) {
			long working = village.citizens.stream().filter(c -> c.livingAdult() && c.job == job).count();
			open += Math.max(0, village.jobTargets.getOrDefault(job, 0) - working);
		}
		return open;
	}

	public static int alight(Village destination, TrainState train) {
		int count = train.passengers.size();
		for (Passenger passenger : train.passengers) {
			Citizen old = passenger.citizen();
			Citizen arrived = new Citizen(destination.newId(), old.name, old.child, old.nitwit);
			arrived.variant = old.variant;
			arrived.job = Job.IDLE;
			arrived.homeBuildingId = null;
			destination.citizens.add(arrived);
		}
		train.passengers.clear();
		if (count > 0) {
			Homes.assign(destination);
			JobAssigner.assign(destination);
		}
		return count;
	}

	public static Village fallback(CivWorldState state, Passenger passenger, Village gone) {
		Optional<Village> origin = village(state, passenger.originVillageId());
		if (origin.filter(v -> v.status == Village.Status.RULED).isPresent()) {
			return origin.get();
		}
		Optional<Kingdom> kingdom = state.kingdoms.stream()
			.filter(k -> k.villageIds.contains(passenger.originVillageId()))
			.findFirst();
		Optional<Village> nearest = state.villages.stream()
			.filter(v -> v.status == Village.Status.RULED && v.id != gone.id)
			.filter(v -> kingdom.map(k -> k.villageIds.contains(v.id)).orElse(false))
			.min(Comparator.<Village>comparingDouble(v -> distance(v, origin.orElse(gone))).thenComparingInt(v -> v.id));
		return nearest.or(() -> origin).orElse(gone);
	}

	private static double distance(Village a, Village b) {
		return Math.hypot(a.centre.x() - b.centre.x(), a.centre.z() - b.centre.z());
	}

	public static Optional<Village> village(CivWorldState state, int id) {
		return state.villages.stream().filter(v -> v.id == id).findFirst();
	}
}
