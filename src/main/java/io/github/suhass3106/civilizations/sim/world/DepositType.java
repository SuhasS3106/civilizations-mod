package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public record DepositType(Kind kind, String era) {
	public static Set<Kind> visible(List<DepositType> types, String kingdomEra, Function<String, EraType> eras) {
		EraType reached = eras.apply(kingdomEra);
		return types.stream()
			.filter(type -> eras.apply(type.era()).id().equals(type.era()))
			.filter(type -> reached.reaches(eras.apply(type.era())))
			.map(DepositType::kind)
			.collect(Collectors.toUnmodifiableSet());
	}
}
