package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.DailyStep;
import io.github.suhass3106.civilizations.sim.Homes;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.Comparator;
import java.util.List;

public final class TrainPassengers {
	private static final List<Job> JOBS = List.of(Job.BUILDER, Job.FARMER, Job.TRADER);

	private TrainPassengers() {
	}

	public static int board(Village origin, Village destination, TrainState train, RailSettings settings) {
		List<Citizen> movers = origin.citizens.stream()
			.filter(c -> c.civilianAdult() && (c.job == Job.IDLE || c.homeBuildingId == null))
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

	static int boardAt(CivWorldState state, Village origin, Village destination, TrainState train,
			RailSettings settings) {
		if (TrainCargo.isAbroad(state, train, origin)) {
			return boardToGoHome(state, origin, train, settings);
		}
		return TrainCargo.isAbroad(state, train, destination)
			? boardVisitors(origin, train, settings) : board(origin, destination, train, settings);
	}

	private static long freeSeats(TrainState train, RailSettings settings) {
		return train.count(CarKind.COACH) * settings.coachSeats() - train.passengers.size();
	}

	private static int boardVisitors(Village origin, TrainState train, RailSettings settings) {
		List<Citizen> idle = origin.citizens.stream().filter(c -> c.civilianAdult() && c.job == Job.IDLE)
			.sorted(Comparator.comparingInt(c -> c.id))
			.limit(Math.max(0, Math.min(settings.deals().visitorsPerStop(), freeSeats(train, settings))))
			.toList();
		for (Citizen citizen : idle) {
			origin.citizens.remove(citizen);
			train.passengers.add(new Passenger(origin.id, citizen, true));
		}
		return idle.size();
	}

	private static int boardToGoHome(CivWorldState state, Village host, TrainState train, RailSettings settings) {
		List<Visitor> leaving = state.rail.visitors.stream()
			.filter(visitor -> visitor.hostVillageId() == host.id
				&& train.service.stops().contains(visitor.passenger().originVillageId()))
			.limit(Math.max(0, freeSeats(train, settings))).toList();
		leaving.forEach(visitor -> {
			state.rail.visitors.remove(visitor);
			train.passengers.add(visitor.passenger());
		});
		return leaving.size();
	}

	static int arrive(CivWorldState state, Village stop, TrainState train, RailSettings settings) {
		boolean isAbroad = TrainCargo.isAbroad(state, train, stop);
		List<Passenger> leaving = train.passengers.stream()
			.filter(passenger -> passenger.visitor()
				? isAbroad || passenger.originVillageId() == stop.id : !isAbroad)
			.toList();
		train.passengers.removeAll(leaving);
		for (Passenger passenger : leaving) {
			if (passenger.visitor() && isAbroad) {
				state.rail.visitors.add(new Visitor(stop.id, passenger));
				Villages.byId(state, train.villageId)
					.ifPresent(owner -> owner.treasury.deposit(settings.deals().visitorFare()));
			}
		}
		settle(stop, leaving.stream().filter(passenger -> !passenger.visitor() || !isAbroad).toList());
		return leaving.size();
	}

	public static void sendStrandedHome(CivWorldState state) {
		for (Visitor visitor : List.copyOf(state.rail.visitors)) {
			int home = visitor.passenger().originVillageId();
			boolean hasAWayBack = RailDeals.mayStop(state, home, visitor.hostVillageId()) && state.rail.trains.stream()
				.anyMatch(train -> train.service.stops().contains(home)
					&& train.service.stops().contains(visitor.hostVillageId()));
			if (!hasAWayBack) {
				Villages.byId(state, home).ifPresent(village -> settle(village, List.of(visitor.passenger())));
				state.rail.visitors.remove(visitor);
			}
		}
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
		settle(destination, train.passengers);
		train.passengers.clear();
		return count;
	}

	private static void settle(Village destination, List<Passenger> passengers) {
		for (Passenger passenger : passengers) {
			Citizen arrived = passenger.citizen().movedTo(destination);
			arrived.job = Job.IDLE;
			destination.citizens.add(arrived);
		}
		if (!passengers.isEmpty()) {
			Homes.assign(destination);
			JobAssigner.assign(destination);
		}
	}
}
