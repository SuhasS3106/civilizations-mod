package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;

public record GunBuild(String weaponId, String barrelMetal, String stockWood, Map<String, String> attachments,
		int stockColour, String name, String maker, int extraSlots) {
	public static final int LONGEST_NAME = 32;
	public static final int NO_COLOUR = -1;
	private static final String EXTRA = "extra_";

	public GunBuild {
		attachments = Map.copyOf(attachments);
	}

	public static GunBuild plain(String weaponId) {
		return new GunBuild(weaponId, "", "", Map.of(), NO_COLOUR, "", "", 0);
	}

	public static GunBuild of(String weaponId, String barrelMetal, String stockWood) {
		return new GunBuild(weaponId, barrelMetal, stockWood, Map.of(), NO_COLOUR, "", "", 0);
	}

	public List<String> slots(GunStats base) {
		List<String> slots = new ArrayList<>(base.slots());
		for (int i = 1; i <= extraSlots; i++) {
			slots.add(EXTRA + i);
		}
		return slots;
	}

	public boolean accepts(GunStats base, String slot, Attachment attachment) {
		return !attachment.slot().equals(Attachment.METAL) && slots(base).contains(slot)
			&& (slot.startsWith(EXTRA) || slot.equals(attachment.slot()))
			&& !attachments.containsValue(attachment.id());
	}

	public Optional<GunBuild> attach(GunStats base, String slot, Attachment attachment) {
		if (attachments.containsKey(slot) || !accepts(base, slot, attachment)) {
			return Optional.empty();
		}
		Map<String, String> more = new TreeMap<>(attachments);
		more.put(slot, attachment.id());
		return Optional.of(with(more));
	}

	public GunBuild detach(String slot) {
		Map<String, String> fewer = new TreeMap<>(attachments);
		fewer.remove(slot);
		return with(fewer);
	}

	public GunBuild styled(int colour, String newName) {
		return new GunBuild(weaponId, barrelMetal, stockWood, attachments, colour, newName, maker, extraSlots);
	}

	public GunBuild masterwork(String newName, String gunsmith) {
		return new GunBuild(weaponId, barrelMetal, stockWood, attachments, stockColour, newName, gunsmith, extraSlots + 1);
	}

	private GunBuild with(Map<String, String> changed) {
		return new GunBuild(weaponId, barrelMetal, stockWood, changed, stockColour, name, maker, extraSlots);
	}

	public GunStats stats(GunStats base, Function<String, Optional<Attachment>> known) {
		Map<GunNumber, Double> factors = new TreeMap<>();
		List<String> parts = new ArrayList<>(attachments.values());
		parts.add(barrelMetal);
		for (String part : parts) {
			known.apply(part).ifPresent(attachment -> attachment.factors()
				.forEach((number, factor) -> factors.merge(number, factor, (one, other) -> one * other)));
		}
		return base.times(factors);
	}
}
