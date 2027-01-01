package io.github.suhass3106.civilizations.sim;

import java.util.Set;

public enum VillageKind {
	SETTLEMENT(Centre.TOWN_HALL, Trait.values()),
	OUTPOST(Centre.NOTHING, Trait.PAYS_TAXES, Trait.GROWS_ALONE),
	COMPLEX(Centre.FLAG, Trait.SPREADS_LAND);

	public enum Centre {
		TOWN_HALL,
		FLAG,
		NOTHING
	}

	public enum Trait {
		HAS_CIVILIANS,
		PAYS_TAXES,
		PAYS_FOR_ITSELF,
		GROWS_ALONE,
		SPREADS_LAND
	}

	private final Centre centre;
	private final Set<Trait> traits;

	VillageKind(Centre centre, Trait... traits) {
		this.centre = centre;
		this.traits = Set.of(traits);
	}

	public Centre centre() {
		return centre;
	}

	public boolean has(Trait trait) {
		return traits.contains(trait);
	}

	public boolean canBeCaptured() {
		return centre != Centre.NOTHING;
	}
}
