package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.List;

public record GunsmithShop(String id, String topic, List<Integer> levels, int gunsPerDay, int mostGuns, long metal,
		long wood, int orderDays, int repairPrice, Masterwork masterwork, List<GunsmithOffer> offers) {
	public record Masterwork(String weaponId, int days, int price, List<String> names) {
		public Masterwork {
			names = List.copyOf(names);
		}
	}

	public static final GunsmithShop NONE = new GunsmithShop("", "", List.of(0), 0, 0, 0, 0, 0, 0,
		new Masterwork("", 0, 0, List.of("")), List.of());

	public GunsmithShop {
		levels = List.copyOf(levels);
		offers = List.copyOf(offers);
	}

	public int level(int gunsMade) {
		return (int) Math.max(1, levels.stream().filter(needed -> gunsMade >= needed).count());
	}

	public boolean isHighest(int level) {
		return level >= levels.size() && levels.size() > 1;
	}

	public List<GunsmithOffer> offers(int level) {
		return offers.stream().filter(offer -> offer.level() <= level).toList();
	}
}
