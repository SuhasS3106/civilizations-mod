package io.github.suhass3106.civilizations.sim.military.gun;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer.Kind;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

public final class Gunsmith {
	private Gunsmith() {
	}

	public static GunsmithWork work(CivWorldState state, SoldierId id) {
		return state.military.gunsmiths.getOrDefault(id, GunsmithWork.NEW);
	}

	public static int level(CivWorldState state, GunsmithShop shop, SoldierId id) {
		return shop.level(work(state, id).gunsMade());
	}

	public static List<GunsmithOffer> offers(CivWorldState state, GunsmithShop shop, SoldierId id) {
		if (!hasTopic(state, shop.topic(), id.villageId()) || worker(state, id).isEmpty()) {
			return List.of();
		}
		return shop.offers(level(state, shop, id)).stream()
			.filter(offer -> hasTopic(state, offer.topic(), id.villageId()))
			.toList();
	}

	public static long stock(Village village, GunsmithShop shop, GunsmithOffer offer) {
		return switch (offer.kind()) {
			case GOODS -> offer.uses();
			case GUN -> village.stockpile.count(offer.item());
			case ORDER -> Math.min(offer.uses(), possibleGuns(village, shop));
		};
	}

	public static void sell(CivWorldState state, GunsmithShop shop, SoldierId id, GunsmithOffer offer) {
		Villages.byId(state, id.villageId()).ifPresent(village -> {
			switch (offer.kind()) {
				case GOODS -> { }
				case GUN -> village.stockpile.remove(offer.item(), 1);
				case ORDER -> {
					village.stockpile.remove(Goods.METAL, shop.metal());
					village.stockpile.remove(Goods.WOOD, shop.wood());
					addGuns(state, id, 1);
				}
			}
		});
	}

	public static void daily(CivWorldState state, GunsmithShop shop, Village village, long day) {
		if (!hasTopic(state, shop.topic(), village.id)) {
			return;
		}
		List<SoldierId> workers = village.citizens.stream()
			.filter(Gunsmith::works)
			.map(citizen -> new SoldierId(village.id, citizen.id))
			.sorted(Comparator.comparingInt(SoldierId::citizenId))
			.toList();
		for (SoldierId id : workers) {
			for (int i = 0; i < shop.gunsPerDay(); i++) {
				makeGun(state, shop, village, id);
			}
			masterwork(state, shop, id, day);
		}
	}

	private static void makeGun(CivWorldState state, GunsmithShop shop, Village village, SoldierId id) {
		List<GunsmithOffer> guns = shop.offers(level(state, shop, id)).stream()
			.filter(offer -> offer.kind() == Kind.GUN && hasTopic(state, offer.topic(), village.id)).toList();
		long inStock = guns.stream().mapToLong(gun -> village.stockpile.count(gun.item())).sum();
		if (inStock >= shop.mostGuns() || possibleGuns(village, shop) == 0) {
			return;
		}
		guns.stream().min(Comparator.comparingLong(gun -> village.stockpile.count(gun.item()))).ifPresent(gun -> {
			village.stockpile.remove(Goods.METAL, shop.metal());
			village.stockpile.remove(Goods.WOOD, shop.wood());
			village.stockpile.add(gun.item(), 1);
			addGuns(state, id, 1);
		});
	}

	public static Optional<GunBuild> masterwork(CivWorldState state, GunsmithShop shop, SoldierId id, long day) {
		GunsmithWork work = work(state, id);
		boolean isTooSoon = work.lastMasterworkDay() != GunsmithWork.NEVER
			&& day - work.lastMasterworkDay() < shop.masterwork().days();
		if (!shop.isHighest(shop.level(work.gunsMade())) || work.masterwork().isPresent() || isTooSoon) {
			return Optional.empty();
		}
		return worker(state, id).map(gunsmith -> {
			List<String> names = shop.masterwork().names();
			SplittableRandom random = new SplittableRandom(31L * (31L * id.villageId() + id.citizenId()) + day);
			GunBuild build = GunBuild.plain(shop.masterwork().weaponId())
				.masterwork(names.get(random.nextInt(names.size())), gunsmith.name);
			state.military.gunsmiths.put(id, work.finished(build, day));
			return build;
		});
	}

	public static void sellMasterwork(CivWorldState state, SoldierId id) {
		state.military.gunsmiths.computeIfPresent(id, (key, work) -> work.soldMasterwork());
	}

	public static void forgetTheDead(CivWorldState state) {
		state.military.gunsmiths.keySet().removeIf(id -> citizen(state, id).filter(Citizen::livingAdult).isEmpty());
	}

	private static void addGuns(CivWorldState state, SoldierId id, int guns) {
		state.military.gunsmiths.put(id, work(state, id).made(guns));
	}

	private static long possibleGuns(Village village, GunsmithShop shop) {
		return Math.min(village.stockpile.count(Goods.METAL) / Math.max(1, shop.metal()),
			village.stockpile.count(Goods.WOOD) / Math.max(1, shop.wood()));
	}

	private static boolean hasTopic(CivWorldState state, String topic, int villageId) {
		if (topic.isEmpty()) {
			return true;
		}
		return Kingdoms.of(state, villageId)
			.map(kingdom -> state.military.research.get(kingdom.id))
			.filter(research -> research.finished.contains(topic))
			.isPresent();
	}

	private static Optional<Citizen> worker(CivWorldState state, SoldierId id) {
		return citizen(state, id).filter(Gunsmith::works);
	}

	private static boolean works(Citizen citizen) {
		return citizen.livingAdult() && citizen.job == Job.GUNSMITH && !citizen.striking && citizen.workplaceId != null;
	}

	private static Optional<Citizen> citizen(CivWorldState state, SoldierId id) {
		return Villages.byId(state, id.villageId())
			.flatMap(village -> village.citizens.stream().filter(citizen -> citizen.id == id.citizenId()).findFirst());
	}
}
