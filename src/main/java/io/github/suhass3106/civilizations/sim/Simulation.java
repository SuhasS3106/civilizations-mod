package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import java.util.Comparator;
import java.util.List;

public final class Simulation {
	public static final long DAY_TICKS = 24000;
	public static final long STEP_TICKS = 20;

	private final SimConfig config;

	public Simulation(SimConfig config) {
		this.config = config;
	}

	public void advance(CivWorldState state, long toTick) {
		if (toTick <= state.lastTick) {
			return;
		}
		List<Village> ruled = state.villages.stream()
			.filter(v -> v.status == Village.Status.RULED)
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		long tick = (state.lastTick / STEP_TICKS + 1) * STEP_TICKS;
		for (; tick <= toTick; tick += STEP_TICKS) {
			for (Village v : ruled) {
				continuousStep(v);
				if (tick % DAY_TICKS == 0) {
					DailyStep.run(v, config, new NameGenerator(v.seed));
				}
			}
		}
		state.lastTick = toTick;
	}

	private void continuousStep(Village village) {
		village.approval.drift(village.approval.target(village, config), config);
		long builders = village.citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.BUILDER && !c.striking)
			.count();
		double labour = builders * config.labourPerBuilderStep() * (0.5 + village.approval.value() / 100);
		work(village, labour);
	}

	void work(Village village, double labour) {
		if (village.constructionQueue.isEmpty()) {
			return;
		}
		ConstructionJob job = village.constructionQueue.get(0);
		job.addLabour(labour);
		if (job.done()) {
			village.constructionQueue.remove(0);
			complete(village, job);
		}
	}

	private static void complete(Village village, ConstructionJob job) {
		village.buildings.removeIf(b -> b.id() == job.target.id());
		if (job.type != ConstructionJob.Type.DEMOLISH) {
			village.buildings.add(job.target);
			if (job.effects.buildRadius() > 0) {
				village.buildRadius = job.effects.buildRadius();
			}
			if (job.effects.storage() > 0) {
				village.stockpile.setCapacity(village.stockpile.capacity() + job.effects.storage());
			}
		}
		village.log(job.target.definitionId() + (job.type == ConstructionJob.Type.DEMOLISH ? " demolished" : " finished"));
	}
}
