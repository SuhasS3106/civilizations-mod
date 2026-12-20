package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResourcesViewsTest {
	@Test
	void outpostRowCountsItsCampWorkersAndSlots() {
		CivWorldState state = new CivWorldState();
		Village capital = new Village(1, "Capital", new Pos(0, 64, 0), 1L);
		Kingdom kingdom = Kingdoms.create(state, "Arden", 0x2E86C1);
		Kingdoms.addVillage(state, kingdom, capital);
		Village outpost = new Village(2, "Outpost 2", new Pos(300, 64, 0), 2L);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = 1;
		outpost.resource = ResourceLands.Resource.ORE;
		outpost.stage = StationTowns.Stage.HAMLET;
		outpost.stockpile.add("civilizations:ore", 30);
		outpost.buildingEffects.put(7, new Effects(0, 4, 0, 0, false, 0));
		Citizen worker = new Citizen(11, "Ada", false, false);
		worker.job = Job.CAMP_WORKER;
		outpost.citizens.add(worker);
		Kingdoms.addVillage(state, kingdom, outpost);
		state.villages.add(capital);
		state.villages.add(outpost);
		state.links.add(new Link(2, 1, LinkKind.ROAD, LinkState.BROKEN, 120));

		ViewPart.ResourcesPart part = ResourcesViews.resources(state, capital);

		assertEquals(List.of(new ViewPart.OutpostRow(2, "Outpost 2", ResourceLands.Resource.ORE,
			StationTowns.Stage.HAMLET, 1, 4, 30L, outpost.stockpile.capacity())), part.outposts());
		assertEquals(List.of(new ViewPart.LinkRow(2, 1, LinkKind.ROAD, LinkState.BROKEN, 120,
			new Pos(300, 64, 0), new Pos(0, 64, 0))), part.links());
	}
}
