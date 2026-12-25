package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Village;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public record EnergySources(List<EnergySource> all) {
	public static final EnergySources WOOD_ONLY = new EnergySources(List.of(new EnergySource(Goods.WOOD, 1)));

	public EnergySources {
		all = List.copyOf(all);
	}

	public static EnergySources of(Collection<EnergySource> sources) {
		return new EnergySources(sources.stream().sorted(Comparator.comparing(EnergySource::item)).toList());
	}

	public long units(String item) {
		return all.stream().filter(source -> source.item().equals(item)).mapToLong(EnergySource::units).findFirst()
			.orElse(0);
	}

	public long inStock(Village village) {
		return fuels().stream().mapToLong(source -> source.units() * free(village, source.item())).sum();
	}

	static long free(Village village, String item) {
		return Math.max(0, village.stockpile.count(item) - RecipeStep.kept(village, item));
	}

	List<EnergySource> fuels() {
		return all.stream().filter(source -> !source.item().equals(Goods.WOOD)).toList();
	}
}
