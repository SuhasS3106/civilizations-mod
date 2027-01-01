package io.github.suhass3106.civilizations.world;

public enum TickSlot {
	CITIZEN_BODIES(1),
	TELEGRAPH_POLES(2),
	RAIL_SYNC(4),
	NOTIFICATIONS(5),
	SQUAD_LOOKS(6),
	VILLAGER_ARRIVALS(8),
	BORDER_TITLES(9),
	RUINS(10),
	NETHER_ROADS(11),
	RIVER_SYNC(12),
	FLAG_PREVIEWS(13),
	STATION_RAIL(14),
	RAIL_REPAIR(15),
	BORDER_CHANGES(16),
	SIGNAL_LIGHTS(17),
	ACTIVATION(18),
	GOLEMS(22),
	BELL_TICKETS(24),
	FLAG_RESTORE(28),
	HEROES(32),
	RAIL_QUOTES(34),
	SIDINGS(36),
	SIDING_PLATFORMS(37),
	RUINED_PORTALS(38);

	private final int offset;

	TickSlot(int offset) {
		this.offset = offset;
	}

	public boolean isDue(int tick, int interval) {
		return Math.floorMod(tick - offset, interval) == 0;
	}
}
