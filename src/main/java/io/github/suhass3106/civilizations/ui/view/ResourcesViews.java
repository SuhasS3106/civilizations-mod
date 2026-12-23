package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.CampStep;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.RefineryStep;
import io.github.suhass3106.civilizations.sim.economy.TownWork;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class ResourcesViews {
	private ResourcesViews() {
	}

	public static ViewPart.ResourcesPart resources(CivWorldState state, Village village, SimConfig config) {
		List<Village> members = members(state, village);
		Set<Integer> memberIds = members.stream().map(v -> v.id).collect(Collectors.toSet());
		List<ViewPart.OutpostRow> outposts = members.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST)
			.map(ResourcesViews::outpostRow)
			.toList();
		List<ViewPart.LinkRow> links = state.links.stream()
			.filter(l -> memberIds.contains(l.fromVillageId) || memberIds.contains(l.toVillageId))
			.map(l -> new ViewPart.LinkRow(l.fromVillageId, l.toVillageId, l.kind, l.state, l.length,
				centre(state, l.fromVillageId, village), centre(state, l.toVillageId, village)))
			.toList();
		return new ViewPart.ResourcesPart(village.stockpile.counts(), village.stockpile.capacity(), village.energy,
			flows(state, village, config), outposts, links);
	}

	private static List<ViewPart.FlowRow> flows(CivWorldState state, Village village, SimConfig config) {
		Map<String, Long> made = village.kind == VillageKind.SETTLEMENT ? TownWork.output(village) : Map.of();
		RefineryStep.Batch batch = RefineryStep.plan(village, config.refineryWoodReserve());
		return List.of(
			flow(state, village, Goods.WOOD, made.getOrDefault(Goods.WOOD, 0L), batch.wood()),
			flow(state, village, Goods.ORE, made.getOrDefault(Goods.ORE, 0L), batch.ore()),
			flow(state, village, Goods.METAL, batch.metal(), 0));
	}

	private static ViewPart.FlowRow flow(CivWorldState state, Village village, String good, long made, long used) {
		long onTheWay = state.links.stream()
			.filter(link -> link.toVillageId == village.id)
			.flatMap(link -> link.shipments.stream())
			.filter(shipment -> shipment.good().equals(good))
			.mapToLong(Link.Shipment::amount)
			.sum();
		return new ViewPart.FlowRow(good, made, used, onTheWay);
	}

	private static List<Village> members(CivWorldState state, Village village) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
		if (kingdom.isEmpty()) {
			return List.of(village);
		}
		return kingdom.get().villageIds.stream()
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.toList();
	}

	private static Pos centre(CivWorldState state, int villageId, Village fallback) {
		return Villages.byId(state, villageId).map(v -> v.centre).orElse(fallback.centre);
	}

	private static ViewPart.OutpostRow outpostRow(Village outpost) {
		int workers = (int) outpost.citizens.stream().filter(c -> !c.dead && c.job == Job.CAMP_WORKER).count();
		int workerSlots = outpost.buildingEffects.values().stream().mapToInt(Effects::jobSlots).sum();
		return new ViewPart.OutpostRow(outpost.id, outpost.name, outpost.resource, outpost.stage, workers,
			workerSlots, CampStep.perDay(outpost), outpost.stockpile.total(), outpost.stockpile.capacity());
	}
}
