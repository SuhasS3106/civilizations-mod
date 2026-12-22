package io.github.suhass3106.civilizations.placement;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public record Shortage(String good, long missing) {
	public static final String PROBLEM = "CANNOT_AFFORD";
	private static final String PART = "|";
	private static final String AMOUNT = "=";

	public static String problem(List<Cost> costs, Village village) {
		return PROBLEM + costs.stream()
			.filter(cost -> !cost.canPay(village))
			.map(cost -> PART + cost.good() + AMOUNT + (cost.amount() - cost.available(village)))
			.collect(Collectors.joining());
	}

	public static List<Shortage> parse(String problem) {
		return Arrays.stream(problem.split("\\" + PART))
			.skip(1)
			.map(part -> part.split(AMOUNT))
			.map(pair -> new Shortage(pair[0], Long.parseLong(pair[1])))
			.toList();
	}
}
