package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.Optional;

final class ClaimScene {
	static final String LAND = "r:1:2:0";
	static final Pos SITE = new Pos(600, 70, 0);

	final CivWorldState state = new CivWorldState();
	final Kingdom own = Kingdoms.create(state, "Ash", 1);
	final Kingdom rival = Kingdoms.create(state, "Birch", 2);
	final Village parent = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
	Territory.District district = new Territory.District(LAND, Resource.WOOD);
	Territory.Holder holder;

	ClaimScene() {
		state.villages.add(parent);
		Kingdoms.addVillage(state, own, parent);
		parent.treasury.deposit(Claims.OUTPOST_COINS);
		parent.stockpile.add(Goods.WOOD, Claims.OUTPOST_WOOD);
		addCitizens(Claims.OUTPOST_BUILDERS, Job.BUILDER);
	}

	void addCitizens(int count, Job job) {
		for (int i = 0; i < count; i++) {
			Citizen citizen = new Citizen(parent.newId(), job + " " + i, false, false);
			citizen.job = job;
			parent.citizens.add(citizen);
		}
	}

	Optional<ClaimRefusal> refusal(Pos site) {
		return Claims.refusal(state, district, Optional.ofNullable(holder), parent, site);
	}

	Optional<ClaimRefusal> refusal() {
		return refusal(SITE);
	}

	Village claim() {
		return Claims.start(state, district, Optional.ofNullable(holder), parent, SITE, 1L)
			instanceof Claims.Started started
				? state.villages.stream().filter(v -> v.id == started.villageId()).findFirst().orElseThrow()
				: null;
	}
}
