package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import java.util.function.Function;

public final class ShownRegion {
	private TerritoryRegion shown;
	private TerritoryRegion next;

	public TerritoryRegion update(Area wanted, Function<Area, TerritoryRegion> newest) {
		if (shown == null) {
			shown = newest.apply(wanted);
			return shown;
		}
		next = newest.apply(shown.area());
		if (next != shown) {
			if (next.complete()) {
				shown = next;
			}
			return shown;
		}
		if (shown.complete() && !shown.area().equals(wanted)) {
			next = newest.apply(wanted);
			next.fillFrom(shown);
			shown = next;
		}
		return shown;
	}
}
