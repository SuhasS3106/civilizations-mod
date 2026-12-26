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
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import io.github.suhass3106.civilizations.sim.economy.FactoryStep;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.RecipeStep;
import io.github.suhass3106.civilizations.sim.economy.TownWork;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class ResourcesViews {
	public static final int MAX_LANDS = 6;
	public static final List<String> INDUSTRY = List.of(Goods.COAL, Goods.STEEL, Goods.OIL, Goods.FUEL,
		Goods.ELECTRONICS);
	private static final Set<ClaimRefusal> TAKEN = Set.of(ClaimRefusal.LAND_CLAIMED, ClaimRefusal.HELD_BY_OTHER);

	public record KnownLand(Territory.District district, Optional<Territory.Holder> holder, int x, int z) {
	}

	private ResourcesViews() {
	}

	public static List<ViewPart.LandRow> lands(CivWorldState state, Village parent, List<KnownLand> known,
			Optional<String> hereKey) {
		return known.stream()
			.map(land -> landRow(state, parent, land, hereKey))
			.filter(row -> row.refusal().filter(ClaimRefusal.OUTPOST_EXISTS::equals).isEmpty())
			.filter(row -> row.here() || row.refusal().filter(TAKEN::contains).isEmpty())
			.sorted(Comparator.comparing((ViewPart.LandRow row) -> !row.here())
				.thenComparingInt(ViewPart.LandRow::distance)
				.thenComparing(ViewPart.LandRow::key))
			.limit(MAX_LANDS)
			.toList();
	}

	private static ViewPart.LandRow landRow(CivWorldState state, Village parent, KnownLand land,
			Optional<String> hereKey) {
		Pos place = new Pos(land.x(), parent.centre.y(), land.z());
		String key = land.district().key();
		return new ViewPart.LandRow(key, land.district().resource(), land.x(), land.z(),
			(int) Math.round(place.horizontalDistance(parent.centre)), hereKey.filter(key::equals).isPresent(),
			Claims.refusal(state, land.district(), land.holder(), parent, place));
	}

	public static ViewPart.ResourcesPart resources(CivWorldState state, Village village, SimConfig config) {
		return resources(state, village, config, List.of(), EnergySources.WOOD_ONLY);
	}

	public static ViewPart.ResourcesPart resources(CivWorldState state, Village village, SimConfig config,
			List<ViewPart.LandRow> lands, EnergySources energySources) {
		List<Village> members = members(state, village);
		Set<Integer> memberIds = members.stream().map(v -> v.id).collect(Collectors.toSet());
		List<ViewPart.OutpostRow> outposts = members.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST)
			.map(ResourcesViews::outpostRow)
			.toList();
		List<ViewPart.LinkRow> links = state.links.stream()
			.filter(l -> memberIds.contains(l.fromVillageId) || memberIds.contains(l.toVillageId))
			.map(l -> new ViewPart.LinkRow(l.fromVillageId, l.toVillageId, l.kind, l.state, l.length,
				centre(state, l.fromVillageId, village), centre(state, l.toVillageId, village),
				Telegraph.wire(state, l)))
			.toList();
		return new ViewPart.ResourcesPart(village.stockpile.counts(), village.stockpile.capacity(), village.energy,
			flows(state, village, config, energySources), outposts, links, lands);
	}

	private static List<ViewPart.FlowRow> flows(CivWorldState state, Village village, SimConfig config,
			EnergySources energySources) {
		Map<String, Long> made = village.kind == VillageKind.SETTLEMENT ? TownWork.output(village) : Map.of();
		FactoryStep.Batch batch = FactoryStep.plan(village, config.refineryWoodReserve(), energySources);
		List<RecipeStep.Made> recipes = RecipeStep.plan(village, energySources);
		return Stream.concat(Stream.of(
			flow(state, village, Goods.WOOD, made.getOrDefault(Goods.WOOD, 0L), batch.wood()),
			flow(state, village, Goods.ORE, made.getOrDefault(Goods.ORE, 0L), batch.ore()),
			flow(state, village, Goods.METAL, batch.metal(), used(recipes, Goods.METAL)),
			flow(state, village, Goods.POWDER, batch.powder(), 0)),
			INDUSTRY.stream().map(good -> flow(state, village, good,
				recipes.stream().mapToLong(each -> each.made(good)).sum(), used(recipes, good)))).toList();
	}

	private static long used(List<RecipeStep.Made> recipes, String good) {
		return recipes.stream().mapToLong(each -> each.used(good)).sum();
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
