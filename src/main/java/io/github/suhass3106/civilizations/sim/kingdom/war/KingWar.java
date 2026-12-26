package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Demand;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Pay;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.Upgrades;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftBuilding;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.news.NewsNotice;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.siege.Gates;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.tactic.Landings;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class KingWar {
	public static final int SMALLEST_ARMY = 10;
	public static final int RECRUITS_IN_A_DAY = 5;
	public static final int PEACE_FOR_A_NEW_RULER = 10;
	public static final double NEEDED_CHANCE = 0.6;
	public static final double AGGRESSIVE_CHANCE = 0.5;
	public static final double SIEGE_CHANCE = 0.4;
	public static final double CHANCE_AGAINST_A_LATER_ERA = 0.9;
	public static final double LONGEST_MARCH = 4000;
	public static final String DECLARED = "war_for_";
	private static final int DAYS_OF_PAY = 5;
	private static final String LAND_MINE = "civilizations:land_mine";
	private static final String SIEGE_STRATEGY = "civilizations:bombard_then_attack";
	private static final String SIEGE_TACTICS = "siege_tactics";
	private static final int MINES_PER_FIELD = 8;
	private static final double MINE_OFFSET = 32;
	private static final long ALLIANCE_GIFT = 200;
	private static final long WEAPON_PRICE = 25;
	private static final int WEAPONS_BOUGHT = 10;

	private KingWar() {
	}

	public static void daily(CivWorldState state, SimConfig config, MilitaryCatalog catalog, TopicTree topics,
			PlayerPlaces players, RoutePlanner routes, long day) {
		state.kingdoms.stream()
			.sorted(Comparator.comparingInt(k -> k.id))
			.filter(k -> !k.playerRuled())
			.forEach(king -> {
				recruit(state, catalog, topics, king);
				Upgrades.kingDaily(state, topics, catalog, king.id);
				CraftBuilding.kingDaily(state, catalog, topics, king);
				keepTheChestFull(state, king);
				boolean atWar = state.military.wars.stream().anyMatch(war -> war.attackers.contains(king.id)
					|| war.defenders.contains(king.id));
				if (!atWar) {
					startAWar(state, catalog, players, king, day);
					Raids.unpaid(state, king.id, day)
						.ifPresent(demand -> takeByForce(state, catalog, players, routes, king, demand, day));
				} else {
					layMines(state, catalog, topics, king);
					seekAlliesAndWeapons(state, catalog, king);
				}
				List.copyOf(state.military.armies).stream()
					.filter(army -> army.kingdomId == king.id && isFree(state, army))
					.forEach(army -> command(state, config, catalog, routes, king, army));
			});
	}

	private static void recruit(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom king) {
		List<UnitType> eligible = catalog.units().stream()
			.filter(unit -> !unit.isCraft() && unit.npcShare() > 0)
			.filter(unit -> Upgrades.next(state, topics, catalog, king.id, unit.id()).isEmpty())
			.toList();
		if (eligible.isEmpty()) {
			return;
		}
		Map<String, Long> counts = soldierCounts(state, king);
		for (int villageId : List.copyOf(king.villageIds)) {
			eligible.stream()
				.sorted(Comparator.comparingDouble((UnitType unit) ->
					counts.getOrDefault(unit.id(), 0L) / unit.npcShare()).thenComparing(UnitType::id))
				.filter(unit -> {
					if (Recruitment.order(state, catalog, topics, villageId, unit.id(), RECRUITS_IN_A_DAY)
							instanceof Recruitment.Accepted) {
						counts.merge(unit.id(), (long) RECRUITS_IN_A_DAY, Long::sum);
						return true;
					}
					return false;
				})
				.findFirst();
		}
	}

	private static Map<String, Long> soldierCounts(CivWorldState state, Kingdom king) {
		Map<String, Long> counts = new HashMap<>();
		for (Army army : state.military.armies) {
			if (army.kingdomId != king.id) {
				continue;
			}
			for (var squad : army.squads) {
				for (var soldier : squad.members) {
					counts.merge(soldier.unitId, 1L, Long::sum);
				}
			}
		}
		Set<Integer> villageIds = new HashSet<>(king.villageIds);
		for (var training : state.military.training) {
			if (villageIds.contains(training.villageId())) {
				counts.merge(training.unitId(), (long) training.citizens().size(), Long::sum);
			}
		}
		return counts;
	}

	private static void keepTheChestFull(CivWorldState state, Kingdom king) {
		long missing = DAYS_OF_PAY * Pay.dailyCost(state, king.id) - WarChest.balance(state, king.id);
		if (missing > 0) {
			Villages.byId(state, king.capitalId).ifPresent(capital ->
				WarChest.deposit(state, king.id, capital.treasury.withdrawUpTo(missing)));
		}
	}

	private static void startAWar(CivWorldState state, MilitaryCatalog catalog, PlayerPlaces players, Kingdom king,
			long day) {
		double own = VictoryChance.fieldStrength(state, catalog, king.id);
		Optional<Village> capital = Villages.byId(state, king.capitalId);
		if (VictoryChance.readySoldiers(state, king.id) < SMALLEST_ARMY || capital.isEmpty()) {
			return;
		}
		Vec3d home = place(capital.get());
		state.kingdoms.stream()
			.filter(enemy -> enemy.id != king.id && mayBeAttacked(state, players, king, enemy, day))
			.filter(enemy -> nearestTown(state, enemy, home).isPresent())
			.sorted(Comparator.comparingInt(enemy -> enemy.id))
			.forEach(enemy -> {
				double chance = nearestTown(state, enemy, home)
					.map(town -> VictoryChance.of(own, VictoryChance.defence(state, catalog, town))).orElse(0.0);
				if (chance >= needed(state, catalog, king, enemy) && !isAtWar(state, king)) {
					WarReason.of(state, king, enemy, chance)
						.ifPresent(reason -> act(state, king, enemy, reason, chance, day));
				}
			});
	}

	private static void act(CivWorldState state, Kingdom king, Kingdom enemy, WarReason reason, double chance,
			long day) {
		if (!reason.startsWithADemand() || (reason == WarReason.WEAKNESS && !enemy.playerRuled() && chance >= WarReason.EASY_VICTORY)) {
			declare(state, king, enemy, reason);
		} else if (!Raids.isBusy(state, king.id)) {
			Raids.demand(state, king, enemy, WarReason.wantedGood(state, king, enemy), chance, day);
		}
	}

	private static void takeByForce(CivWorldState state, MilitaryCatalog catalog, PlayerPlaces players, RoutePlanner routes, Kingdom king,
			Demand demand, long day) {
		Optional<Kingdom> enemy = Kingdoms.byId(state, demand.to())
			.filter(other -> mayBeAttacked(state, players, king, other, day));
		if (enemy.isEmpty()) {
			return;
		}
		if (!Raids.isPatient(state, demand)) {
			declare(state, king, enemy.get(), WarReason.SHORTAGE);
			return;
		}
		Optional<Army> raiders = state.military.armies.stream()
			.filter(army -> army.kingdomId == king.id && isFree(state, army))
			.max(Comparator.comparingDouble(army -> VictoryChance.strength(state, catalog, army)));
		Optional<Village> target = raiders
			.flatMap(army -> Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList()))
			.flatMap(from -> nearestTown(state, enemy.get(), from));
		if (target.isPresent()) {
			Raids.start(state, routes, demand, raiders.get(), target.get());
		} else {
			state.military.records.demands.remove(demand);
		}
	}

	private static void declare(CivWorldState state, Kingdom king, Kingdom enemy, WarReason reason) {
		Raids.forget(state, king.id, enemy.id);
		Wars.declare(state, king, enemy, reason.key, state.lastTick);
		enemy.rulers.forEach(ruler -> enemy.pendingNotices.add(
			new NewsNotice(ruler, state.lastTick, DECLARED + reason.key, List.of(king.name)).text()));
	}

	private static boolean isAtWar(CivWorldState state, Kingdom king) {
		return state.kingdoms.stream().anyMatch(other -> Wars.atWar(state, king.id, other.id));
	}

	private static boolean mayBeAttacked(CivWorldState state, PlayerPlaces players, Kingdom king, Kingdom enemy,
			long day) {
		if (Peace.truce(state, king.id, enemy.id, day)) {
			return false;
		}
		return !enemy.playerRuled() || day - enemy.crownedDay >= WarDifficulty.of(state).quietDays()
			&& enemy.rulers.stream().anyMatch(ruler -> players.of(ruler).isPresent());
	}

	static boolean isOfALaterEra(MilitaryCatalog catalog, Kingdom enemy, Kingdom king) {
		return catalog.era(enemy.era).order() > catalog.era(king.era).order();
	}

	private static double needed(CivWorldState state, MilitaryCatalog catalog, Kingdom king, Kingdom enemy) {
		double base = isOfALaterEra(catalog, enemy, king) ? CHANCE_AGAINST_A_LATER_ERA
			: (king.personality == Personality.AGGRESSIVE ? AGGRESSIVE_CHANCE : NEEDED_CHANCE);
		return Math.min(WarDifficulty.MAX_CHANCE, base + WarDifficulty.of(state).addedChance());
	}

	private static double neededForASiege(CivWorldState state, MilitaryCatalog catalog, Kingdom king, Kingdom enemy) {
		double base = isOfALaterEra(catalog, enemy, king) ? CHANCE_AGAINST_A_LATER_ERA : SIEGE_CHANCE;
		return Math.min(WarDifficulty.MAX_CHANCE, base + WarDifficulty.of(state).addedChance());
	}

	private static double strengthAt(CivWorldState state, MilitaryCatalog catalog, Army army, Village town) {
		return VictoryChance.strength(state, catalog, army) + state.military.armies.stream()
			.filter(other -> other != army && other.kingdomId == army.kingdomId && !other.garrison)
			.filter(other -> isAt(other, town))
			.mapToDouble(other -> VictoryChance.strength(state, catalog, other)).sum();
	}

	private static boolean isAt(Army army, Village town) {
		return Optional.ofNullable(army.march).map(March::end)
			.or(() -> Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList()))
			.filter(place -> distance(town, place) <= Sieges.RING).isPresent();
	}

	private static boolean jumps(CivWorldState state, MilitaryCatalog catalog, RoutePlanner routes, Army army,
			Village town) {
		return AirDrop.jumps(catalog, army) && routes.ground()
			.filter(ground -> AirDrop.order(state, catalog, army, place(town), ground, state.lastTick).isEmpty()).isPresent();
	}

	private static boolean isFree(CivWorldState state, Army army) {
		return !army.garrison && army.march == null && !Landings.isBusy(army) && !army.isInTheAir()
			&& !Raids.isRaiding(state, army.id)
			&& Battles.battleOf(state, army.id).isEmpty();
	}

	private static void layMines(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom king) {
		if (catalog.weapon(LAND_MINE).isEmpty() || Recruitment.isLocked(state, topics, king.id, LAND_MINE)) {
			return;
		}
		for (int villageId : king.villageIds) {
			Villages.byId(state, villageId).filter(v -> v.kind != VillageKind.OUTPOST).ifPresent(town -> {
				Vec3d spot = place(town).add(new Vec3d(town.buildRadius + MINE_OFFSET, 0, 0));
				boolean alreadyMined = state.military.records.minefields.stream()
					.anyMatch(field -> field.kingdomId() == king.id
						&& field.middle().subtract(place(town)).horizontalLength() <= town.buildRadius + 64);
				if (!alreadyMined) {
					Minefields.lay(state, catalog, topics, king, LAND_MINE, spot, MINES_PER_FIELD);
				}
			});
		}
	}

	private static void seekAlliesAndWeapons(CivWorldState state, MilitaryCatalog catalog, Kingdom king) {
		boolean facesLaterEra = state.kingdoms.stream()
			.anyMatch(enemy -> Wars.atWar(state, king.id, enemy.id) && isOfALaterEra(catalog, enemy, king));
		if (!facesLaterEra) {
			return;
		}
		Optional<Village> capital = Villages.byId(state, king.capitalId);
		if (capital.isEmpty()) {
			return;
		}
		state.kingdoms.stream()
			.filter(other -> other.id != king.id && !Wars.atWar(state, king.id, other.id))
			.filter(other -> Relations.state(king, other) != RelationState.HOSTILE
				&& Relations.state(king, other) != RelationState.ALLIANCE)
			.sorted(Comparator.comparingInt(k -> k.id))
			.findFirst()
			.ifPresent(prospect -> {
				if (capital.get().treasury.balance() >= ALLIANCE_GIFT * 2) {
					long gift = capital.get().treasury.withdrawUpTo(ALLIANCE_GIFT);
					Villages.byId(state, prospect.capitalId).ifPresent(v -> v.treasury.deposit(gift));
					Relations.event(king, prospect.id, "alliance_seek", 20);
					Relations.event(prospect, king.id, "alliance_seek", 20);
				}
			});
		state.kingdoms.stream()
			.filter(seller -> seller.id != king.id && !Wars.atWar(state, king.id, seller.id))
			.filter(seller -> Relations.state(king, seller) != RelationState.HOSTILE && isOfALaterEra(catalog, seller, king))
			.sorted(Comparator.comparingInt(k -> k.id))
			.findFirst()
			.flatMap(seller -> Villages.byId(state, seller.capitalId))
			.ifPresent(sellerCapital -> {
				long available = sellerCapital.stockpile.count(Goods.METAL);
				long want = Math.min(WEAPONS_BOUGHT, available / 2);
				if (want > 0 && capital.get().treasury.balance() >= want * WEAPON_PRICE) {
					long taken = sellerCapital.stockpile.remove(Goods.METAL, want);
					capital.get().stockpile.add(Goods.METAL, taken);
					long paid = capital.get().treasury.withdrawUpTo(taken * WEAPON_PRICE);
					sellerCapital.treasury.deposit(paid);
				}
				long ammoAvail = sellerCapital.stockpile.count(Goods.LIGHT_AMMUNITION);
				long ammoWant = Math.min(WEAPONS_BOUGHT * 4, ammoAvail / 2);
				if (ammoWant > 0 && capital.get().treasury.balance() >= ammoWant * 5) {
					long takenAmmo = sellerCapital.stockpile.remove(Goods.LIGHT_AMMUNITION, ammoWant);
					capital.get().stockpile.add(Goods.LIGHT_AMMUNITION, takenAmmo);
					long paidAmmo = capital.get().treasury.withdrawUpTo(takenAmmo * 5);
					sellerCapital.treasury.deposit(paidAmmo);
				}
			});
	}

	private static Optional<Vec3d> siegeSupplyToCut(CivWorldState state, Kingdom king) {
		return state.military.records.sieges.values().stream()
			.filter(siege -> king.villageIds.contains(siege.villageId()))
			.flatMap(siege -> state.military.armies.stream()
				.filter(enemy -> enemy.kingdomId == siege.besiegerId() && !enemy.garrison)
				.flatMap(enemy -> SiegeSupply.supplyMidpoint(state, enemy).stream()))
			.findFirst();
	}

	private static void command(CivWorldState state, SimConfig config, MilitaryCatalog catalog, RoutePlanner routes,
			Kingdom king, Army army) {
		Optional<Vec3d> middle = Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
		if (middle.isEmpty()) {
			return;
		}
		Optional<Vec3d> cutPoint = siegeSupplyToCut(state, king);
		if (cutPoint.isPresent()) {
			if (cutPoint.get().subtract(middle.get()).horizontalLength() > SiegeSupply.CUT_DISTANCE * 0.5) {
				routes.plan(state, army, middle.get(), cutPoint.get(), march -> start(state, king, army.id, march));
			}
			return;
		}
		Optional<Village> target = state.kingdoms.stream()
			.filter(enemy -> Wars.atWar(state, king.id, enemy.id))
			.flatMap(enemy -> nearestTown(state, enemy, middle.get()).stream())
			.min(Comparator.comparingDouble(town -> distance(town, middle.get())));
		double chance = target.map(town ->
			VictoryChance.of(strengthAt(state, catalog, army, town), VictoryChance.defence(state, catalog, town))).orElse(0.0);
		Optional<Kingdom> enemy = target.flatMap(town -> Kingdoms.of(state, town.id));
		boolean isStrong = enemy.filter(owner -> chance >= needed(state, catalog, king, owner)).isPresent();
		if (isStrong && distance(target.get(), middle.get()) > TownHallClock.RADIUS
				&& jumps(state, catalog, routes, army, target.get())) {
			return;
		}
		boolean besieges = target.filter(town -> Sieges.isAtTheRing(town, army)).isPresent();
		boolean supplyCut = besieges && army.hungryTicks > 0 && SiegeSupply.isCut(state, army, target.get());
		boolean canGoIn = isStrong && !Gates.keepOut(state, target.get().id, king.id);
		if (!canGoIn && !supplyCut && enemy.filter(owner -> chance >= neededForASiege(state, catalog, king, owner)).isPresent()
				&& (besieges || Sieges.canOutlast(state, army, target.get(), config))) {
			if (Research.has(state, king, SIEGE_TACTICS)) {
				army.strategyId = SIEGE_STRATEGY;
			}
			if (!besieges) {
				routes.planAttack(state, army, middle.get(), Sieges.camp(target.get(), middle.get()), target.get(),
					march -> start(state, king, army.id, march), landing -> land(state, catalog, king, army.id, landing));
			}
			return;
		}
		target.filter(town -> canGoIn).or(() -> home(state, king, army)).ifPresent(town -> {
			if (distance(town, middle.get()) <= TownHallClock.RADIUS) {
				return;
			}
			if (canGoIn) {
				routes.planAttack(state, army, middle.get(), place(town), town,
					march -> start(state, king, army.id, march), landing -> land(state, catalog, king, army.id, landing));
			} else {
				routes.plan(state, army, middle.get(), place(town), march -> start(state, king, army.id, march));
			}
		});
	}

	private static void land(CivWorldState state, MilitaryCatalog catalog, Kingdom king, int armyId,
			Optional<Landing> landing) {
		boolean isFree = Armies.byId(state, armyId)
			.filter(army -> army.landing == null && isFree(state, army) && army.kingdomId == king.id).isPresent();
		if (isFree && landing.isPresent()) {
			Landings.begin(state, catalog, armyId, landing);
		}
	}

	private static void start(CivWorldState state, Kingdom king, int armyId, March march) {
		Armies.byId(state, armyId).filter(army -> isFree(state, army) && army.kingdomId == king.id)
			.ifPresent(army -> Marches.start(state, armyId, march, Order.Giver.king(king.id)));
	}

	private static Optional<Village> home(CivWorldState state, Kingdom king, Army army) {
		boolean ownsHome = army.homeVillageId != null && king.villageIds.contains(army.homeVillageId);
		return Villages.byId(state, ownsHome ? army.homeVillageId : king.capitalId)
			.filter(town -> Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList())
				.filter(middle -> distance(town, middle) > town.buildRadius).isPresent());
	}

	private static Optional<Village> nearestTown(CivWorldState state, Kingdom kingdom, Vec3d from) {
		return kingdom.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream())
			.filter(village -> village.kind != VillageKind.OUTPOST && distance(village, from) <= LONGEST_MARCH)
			.min(Comparator.comparingDouble(village -> distance(village, from)));
	}

	private static double distance(Village village, Vec3d from) {
		return place(village).subtract(from).horizontalLength();
	}

	private static Vec3d place(Village village) {
		return TownHallClock.hallPlace(village);
	}
}
