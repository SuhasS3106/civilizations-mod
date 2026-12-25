package io.github.suhass3106.civilizations.sim.military.portal;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.March.Gate;
import java.util.Optional;

public record NetherJourney(March march, boolean blocked) {
	public static final String BLOCKED = "nether_road_blocked";
	public static final double BEFORE_A_PORTAL = 0.5;

	public static NetherJourney walk(CivWorldState state, March march, double blocks) {
		return to(state, march, march.walk(blocks));
	}

	public static NetherJourney to(CivWorldState state, March march, March next) {
		Optional<Gate> last = march.lastGate();
		if (last.filter(gate -> gate.intoTheNether() && isBroken(state, gate)).isPresent()) {
			return new NetherJourney(march, true);
		}
		return march.gates().stream()
			.filter(gate -> gate.intoTheNether() && gate.distance() > march.done() && gate.distance() <= next.done())
			.filter(gate -> !isOpen(state, gate))
			.findFirst()
			.map(gate -> new NetherJourney(march.at(Math.max(march.done(), gate.distance() - BEFORE_A_PORTAL)), true))
			.orElseGet(() -> new NetherJourney(next, false));
	}

	private static boolean isBroken(CivWorldState state, Gate gate) {
		return PortalLinks.byId(state, gate.linkId()).filter(link -> !link.isOpen()).isPresent();
	}

	private static boolean isOpen(CivWorldState state, Gate gate) {
		return PortalLinks.byId(state, gate.linkId()).filter(PortalLink::isOpen).isPresent();
	}
}
