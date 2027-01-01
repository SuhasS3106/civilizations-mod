package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Citizens;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.construction.GoodsCost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public final class Claims {
	public static final long OUTPOST_COINS = 120;
	public static final long OUTPOST_WOOD = 60;
	public static final List<Cost> OUTPOST_COST =
		List.of(new CoinsCost(OUTPOST_COINS), new GoodsCost(Goods.WOOD, OUTPOST_WOOD));
	public static final int OUTPOST_BUILDERS = 4;
	public static final int MAX_DISTANCE = 3000;
	public static final int OUTPOST_BUILD_RADIUS = 32;

	public sealed interface ClaimResult permits Started, Refused {
	}

	public record Started(int villageId) implements ClaimResult {
	}

	public record Refused(ClaimRefusal reason) implements ClaimResult {
	}

	private Claims() {
	}

	public static List<Cost> withOutpost(List<Cost> costs) {
		Map<String, Long> total = new LinkedHashMap<>();
		Stream.concat(OUTPOST_COST.stream(), costs.stream())
			.forEach(cost -> total.merge(cost.good(), cost.amount(), Long::sum));
		return total.entrySet().stream()
			.<Cost>map(entry -> entry.getKey().equals(Goods.COINS)
				? new CoinsCost(entry.getValue()) : new GoodsCost(entry.getKey(), entry.getValue()))
			.toList();
	}

	public static Optional<ClaimRefusal> refusal(CivWorldState state, Territory.District district,
			Optional<Territory.Holder> holder, Village parent, Pos centre) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, parent.id);
		if (kingdom.isEmpty()) {
			return Optional.of(ClaimRefusal.NO_KINGDOM);
		}
		int kingdomId = kingdom.get().id;
		if (!DistrictKey.isClaimable(district.key())) {
			return Optional.of(ClaimRefusal.NOT_RESOURCE_LAND);
		}
		if (state.claimedLands.containsKey(district.key())) {
			return Optional.of(ClaimRefusal.LAND_CLAIMED);
		}
		if (holder.isPresent() && !Objects.equals(holder.get().kingdomId(), kingdomId)) {
			return Optional.of(ClaimRefusal.HELD_BY_OTHER);
		}
		if (hasOutpostOn(state, district.key(), kingdomId)) {
			return Optional.of(ClaimRefusal.OUTPOST_EXISTS);
		}
		if (centre.horizontalDistance(parent.centre) > MAX_DISTANCE) {
			return Optional.of(ClaimRefusal.TOO_FAR);
		}
		if (!Cost.canPayAll(OUTPOST_COST, parent)) {
			return Optional.of(ClaimRefusal.CANNOT_PAY);
		}
		return buildersToSend(parent).size() < OUTPOST_BUILDERS
			? Optional.of(ClaimRefusal.NOT_ENOUGH_BUILDERS) : Optional.empty();
	}

	private static List<Citizen> buildersToSend(Village parent) {
		return parent.citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.BUILDER)
			.sorted(Comparator.comparingInt(c -> c.id))
			.limit(OUTPOST_BUILDERS)
			.toList();
	}

	public static ClaimResult start(CivWorldState state, Territory.District district, Optional<Territory.Holder> holder,
			Village parent, Pos centre, long day) {
		Optional<ClaimRefusal> refusal = refusal(state, district, holder, parent, centre);
		if (refusal.isPresent()) {
			return new Refused(refusal.get());
		}
		if (!Cost.payAll(OUTPOST_COST, parent)) {
			return new Refused(ClaimRefusal.CANNOT_PAY);
		}
		List<Citizen> builders = buildersToSend(parent);
		int id = Kingdoms.nextVillageId(state);
		Village outpost = new Village(id, "Outpost " + id, centre, parent.seed + id);
		outpost.kind = VillageKind.OUTPOST;
		outpost.parentId = parent.id;
		outpost.districtKey = district.key();
		outpost.resource = district.resource();
		outpost.buildRadius = OUTPOST_BUILD_RADIUS;
		outpost.autoGrowth = true;
		outpost.jobTargets.put(Job.BUILDER, OUTPOST_BUILDERS);
		state.villages.add(outpost);
		Kingdoms.of(state, parent.id).ifPresent(kingdom -> Kingdoms.addVillage(state, kingdom, outpost));
		builders.forEach(c -> Citizens.move(c, parent, outpost));
		outpost.log("claim started on day " + day);
		return new Started(id);
	}

	public static void finish(CivWorldState state, Village outpost) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, outpost.id);
		if (kingdom.isEmpty()) {
			return;
		}
		Integer owner = state.claimedLands.get(outpost.districtKey);
		if (owner == null) {
			state.claimedLands.put(outpost.districtKey, kingdom.get().id);
		} else if (owner != kingdom.get().id) {
			cancel(state, outpost, kingdom.get());
		}
	}

	public static void handOver(CivWorldState state, Village outpost, Kingdom receiver, Kingdom giver) {
		Kingdoms.addVillage(state, receiver, outpost);
		if (outpost.districtKey != null) {
			state.claimedLands.replace(outpost.districtKey, giver.id, receiver.id);
		}
	}

	public static void settle(CivWorldState state) {
		List.copyOf(state.villages).stream()
			.filter(v -> v.kind == VillageKind.OUTPOST && !v.buildings.isEmpty())
			.filter(v -> !Objects.equals(state.claimedLands.get(v.districtKey), kingdomIdOf(state, v)))
			.forEach(v -> finish(state, v));
	}

	public static boolean holdsItsLand(CivWorldState state, Village village) {
		return village.kind == VillageKind.OUTPOST && state.claimedLands.containsKey(village.districtKey)
			&& Objects.equals(state.claimedLands.get(village.districtKey), kingdomIdOf(state, village));
	}

	private static Integer kingdomIdOf(CivWorldState state, Village village) {
		return Kingdoms.of(state, village.id).map(k -> k.id).orElse(null);
	}

	public static Optional<Village> payer(CivWorldState state, Village village) {
		return village.kind.has(VillageKind.Trait.PAYS_FOR_ITSELF) ? Optional.of(village) : parent(state, village);
	}

	private static Optional<Village> parent(CivWorldState state, Village village) {
		return village.parentId == null ? Optional.empty() : Villages.byId(state, village.parentId);
	}

	public static void followParents(CivWorldState state) {
		for (Village village : state.villages) {
			if (village.kind.has(VillageKind.Trait.PAYS_FOR_ITSELF)) {
				continue;
			}
			if (village.kind.canBeCaptured()) {
				findAParentInTheKingdom(state, village);
			} else {
				followTheParent(state, village);
			}
		}
	}

	private static void findAParentInTheKingdom(CivWorldState state, Village village) {
		village.parentId = parent(state, village)
			.filter(parent -> Objects.equals(kingdomIdOf(state, parent), kingdomIdOf(state, village)))
			.or(() -> nearestSettlement(state, village)).map(parent -> parent.id).orElse(null);
	}

	private static void followTheParent(CivWorldState state, Village outpost) {
		Optional<Village> parent = parent(state, outpost).or(() -> nearestSettlement(state, outpost));
		parent.ifPresent(p -> outpost.parentId = p.id);
		parent.flatMap(p -> Kingdoms.of(state, p.id))
			.ifPresent(kingdom -> Kingdoms.addVillage(state, kingdom, outpost));
	}

	private static boolean hasOutpostOn(CivWorldState state, String key, int kingdomId) {
		return state.villages.stream()
			.filter(v -> v.kind == VillageKind.OUTPOST && key.equals(v.districtKey))
			.anyMatch(v -> Kingdoms.of(state, v.id).filter(k -> k.id == kingdomId).isPresent());
	}

	private static void cancel(CivWorldState state, Village outpost, Kingdom kingdom) {
		Optional<Village> parent = parent(state, outpost);
		parent.ifPresent(p -> refund(p, outpost));
		parent.ifPresent(p -> List.copyOf(outpost.citizens).forEach(c -> Citizens.move(c, outpost, p)));
		kingdom.villageIds.remove(Integer.valueOf(outpost.id));
		Kingdoms.removeVillage(state, outpost);
	}

	private static void refund(Village parent, Village outpost) {
		Cost.giveBackAll(OUTPOST_COST, parent);
		outpost.constructionQueue.forEach(job -> Cost.giveBackAll(job.paid(), parent));
		outpost.log("claim lost, refunded to the parent");
	}

	private static Optional<Village> nearestSettlement(CivWorldState state, Village outpost) {
		return Kingdoms.of(state, outpost.id).stream()
			.flatMap(k -> k.villageIds.stream())
			.map(id -> Villages.byId(state, id))
			.flatMap(Optional::stream)
			.filter(v -> v.kind.has(VillageKind.Trait.PAYS_FOR_ITSELF))
			.min(Comparator.comparingDouble(v -> v.centre.horizontalDistance(outpost.centre)));
	}
}
