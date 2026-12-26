package io.github.suhass3106.civilizations.sim.military.brain;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.SquadMind;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.Optional;

public final class Brains {
	public static final String PROFESSIONAL_TOPIC = "professional_soldiers";
	public static final double DRILLED_EXPERIENCE = 35;
	public static final double VETERAN_EXPERIENCE = 70;

	private Brains() {
	}

	public static Optional<BrainLevel> selected(CivWorldState state, Squad squad) {
		return Armies.ofSquad(state, squad.id)
			.flatMap(army -> Optional.ofNullable(state.military.brainsForTests.get(army.kingdomId)))
			.orElseGet(() -> SquadMind.useNetworks(state) ? Optional.of(level(state, squad)) : Optional.empty());
	}

	public static BrainLevel level(Squad squad) {
		double mean = squad.members.stream().mapToDouble(soldier -> soldier.experience).average().orElse(0);
		if (mean >= VETERAN_EXPERIENCE) {
			return BrainLevel.VETERAN;
		}
		if (mean >= DRILLED_EXPERIENCE) {
			return BrainLevel.DRILLED;
		}
		return BrainLevel.MILITIA;
	}

	public static BrainLevel level(CivWorldState state, Squad squad) {
		return Armies.ofSquad(state, squad.id).map(army -> level(state, army, squad)).orElseGet(() -> level(squad));
	}

	public static BrainLevel level(CivWorldState state, Army army, Squad squad) {
		BrainLevel base = level(squad);
		boolean professional = Kingdoms.byId(state, army.kingdomId)
			.filter(kingdom -> Research.has(state, kingdom, PROFESSIONAL_TOPIC))
			.isPresent();
		if (professional) {
			return switch (base) {
				case MILITIA -> BrainLevel.DRILLED;
				case DRILLED -> BrainLevel.VETERAN;
				case VETERAN, PROFESSIONAL -> BrainLevel.PROFESSIONAL;
			};
		}
		return base;
	}

	public static double accuracyFactor(BrainLevel level) {
		return switch (level) {
			case MILITIA -> 1.0;
			case DRILLED -> 1.06;
			case VETERAN -> 1.12;
			case PROFESSIONAL -> 1.18;
		};
	}

	public static double fearFactor(BrainLevel level) {
		return switch (level) {
			case MILITIA -> 1.0;
			case DRILLED -> 0.94;
			case VETERAN -> 0.88;
			case PROFESSIONAL -> 0.80;
		};
	}

	public static double suppressionFactor(BrainLevel level) {
		return switch (level) {
			case MILITIA -> 1.0;
			case DRILLED -> 0.90;
			case VETERAN -> 0.80;
			case PROFESSIONAL -> 0.70;
		};
	}
}
