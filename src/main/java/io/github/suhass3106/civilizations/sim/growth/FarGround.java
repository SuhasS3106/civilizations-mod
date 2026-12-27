package io.github.suhass3106.civilizations.sim.growth;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

public record FarGround(Set<Pos> network, GroundPad pad) implements SiteSearch.Ground {
	public static FarGround of(SettlementPlan plan) {
		Set<Pos> network = new HashSet<>();
		plan.streets().forEach(street -> addColumns(network, street, plan.site().surfaceY()));
		addColumns(network, plan.square(), plan.site().surfaceY());
		return new FarGround(Set.copyOf(network), plan.site().pad());
	}

	private static void addColumns(Set<Pos> network, Street street, int y) {
		for (int x = street.minX(); x <= street.maxX(); x++) {
			for (int z = street.minZ(); z <= street.maxZ(); z++) {
				network.add(new Pos(x, y, z));
			}
		}
	}

	@Override
	public Optional<SiteSearch.Site> fit(SiteSearch.Site site, Template template) {
		return Optional.of(site).filter(candidate -> isOnThePad(candidate.placed()));
	}

	private boolean isOnThePad(PlacedTemplate placed) {
		return placed.footprint().stream().allMatch(column -> pad.distance(column.x(), column.z()) == 0);
	}
}
