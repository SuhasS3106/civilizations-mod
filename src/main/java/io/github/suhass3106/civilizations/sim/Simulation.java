package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.economy.AmmunitionStep;
import io.github.suhass3106.civilizations.sim.economy.ArsenalStep;
import io.github.suhass3106.civilizations.sim.kingdom.war.KingPeace;
import io.github.suhass3106.civilizations.sim.kingdom.war.KingWar;
import io.github.suhass3106.civilizations.sim.kingdom.war.Occupation;
import io.github.suhass3106.civilizations.sim.kingdom.war.Peace;
import io.github.suhass3106.civilizations.sim.kingdom.war.Raids;
import io.github.suhass3106.civilizations.sim.kingdom.war.SiegeSupply;
import io.github.suhass3106.civilizations.sim.kingdom.war.Sieges;
import io.github.suhass3106.civilizations.sim.kingdom.war.TownHallClock;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarMood;
import io.github.suhass3106.civilizations.sim.military.ArmyLife;
import io.github.suhass3106.civilizations.sim.military.WarChest;
import io.github.suhass3106.civilizations.sim.military.news.CutOffNews;
import io.github.suhass3106.civilizations.sim.military.news.Messages;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.BuildingEffects;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.CampStep;
import io.github.suhass3106.civilizations.sim.economy.LinkStep;
import io.github.suhass3106.civilizations.sim.economy.OutpostLinks;
import io.github.suhass3106.civilizations.sim.economy.TownWork;
import io.github.suhass3106.civilizations.sim.economy.WaterSupply;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Complexes;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.LandNews;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.Revolt;
import io.github.suhass3106.civilizations.sim.kingdom.KingOrders;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.Encounters;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.battle.WorkBudget;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLinks;
import io.github.suhass3106.civilizations.sim.military.portal.RoadSize;
import io.github.suhass3106.civilizations.sim.military.tactic.Commander;
import io.github.suhass3106.civilizations.sim.military.tactic.Landings;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.gun.Gunsmith;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithShop;
import io.github.suhass3106.civilizations.sim.economy.EnergySources;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import io.github.suhass3106.civilizations.sim.research.ResearchNotices;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Optional;
import java.util.function.Supplier;
import io.github.suhass3106.civilizations.sim.rail.train.Trains;
import io.github.suhass3106.civilizations.sim.military.march.TrainMarch;
import io.github.suhass3106.civilizations.sim.rail.build.RailProgress;
import io.github.suhass3106.civilizations.sim.reputation.Reputation;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class Simulation {
	public static final long STEP_TICKS = 20;
	public static final int WATCHED_BACKLOG = 64;
	public static final long LIVE_BATTLE_WORK = 6_400;
	public static final long JUMP_BATTLE_WORK = 128_000;

	private final SimConfig config;
	private final RailSettings railSettings;
	private final KingdomSettings kingdomSettings;
	private final Supplier<BattleRules> battleRules;
	private final Supplier<TopicTree> topics;
	private final Supplier<GunsmithShop> gunsmithShop;
	private LongSupplier clock = System::currentTimeMillis;
	private double labourMultiplier = 1.0;
	private PlayerPlaces playerPlaces = PlayerPlaces.NOBODY;
	private RoutePlanner routePlanner = RoutePlanner.STRAIGHT;
	private Supplier<LandNews> landNews = () -> LandNews.NONE;
	private Supplier<Optional<RoadSize>> netherRoadSize = Optional::empty;
	private Supplier<EnergySources> energySources = () -> EnergySources.WOOD_ONLY;

	public Simulation(SimConfig config) {
		this(config, RailSettings.defaults(), KingdomSettings.defaults());
	}

	public Simulation(SimConfig config, RailSettings railSettings, KingdomSettings kingdomSettings) {
		this(config, railSettings, kingdomSettings, () -> BattleRules.NONE);
	}

	public Simulation(SimConfig config, RailSettings railSettings, KingdomSettings kingdomSettings,
			Supplier<BattleRules> battleRules) {
		this(config, railSettings, kingdomSettings, battleRules, () -> TopicTree.EMPTY);
	}

	public Simulation(SimConfig config, RailSettings railSettings, KingdomSettings kingdomSettings,
			Supplier<BattleRules> battleRules, Supplier<TopicTree> topics) {
		this(config, railSettings, kingdomSettings, battleRules, topics, () -> GunsmithShop.NONE);
	}

	public Simulation(SimConfig config, RailSettings railSettings, KingdomSettings kingdomSettings,
			Supplier<BattleRules> battleRules, Supplier<TopicTree> topics, Supplier<GunsmithShop> gunsmithShop) {
		this.gunsmithShop = gunsmithShop;
		this.battleRules = battleRules;
		this.topics = topics;
		this.config = config;
		this.railSettings = railSettings;
		this.kingdomSettings = kingdomSettings;
	}

	public void setClock(LongSupplier millis) {
		clock = millis;
	}

	public void setPlayerPlaces(PlayerPlaces places) {
		playerPlaces = places;
	}

	public void setRoutePlanner(RoutePlanner planner) {
		routePlanner = planner;
	}

	public void setLandNews(Supplier<LandNews> news) {
		landNews = news;
	}

	public void setNetherRoadSize(Supplier<Optional<RoadSize>> size) {
		netherRoadSize = size;
	}

	public void setEnergySources(Supplier<EnergySources> sources) {
		energySources = sources;
	}

	public void setLabourMultiplier(double multiplier) {
		if (!Double.isFinite(multiplier) || multiplier <= 0) {
			throw new IllegalArgumentException("labour multiplier must be positive: " + multiplier);
		}
		labourMultiplier = multiplier;
	}

	public boolean finishJob(Village village, int jobId) {
		for (int i = 0; i < village.constructionQueue.size(); i++) {
			ConstructionJob job = village.constructionQueue.get(i);
			if (job.id == jobId) {
				village.backlog.addAll(job.items().subList(job.nextIndex(), job.items().size()));
				village.constructionQueue.remove(i);
				complete(village, job);
				return true;
			}
		}
		return false;
	}

	public void advanceAtMostOneDay(CivWorldState state, long toTick) {
		advanceAtMostOneDay(state, toTick, village -> false);
	}

	public void advanceAtMostOneDay(CivWorldState state, long toTick, Predicate<Village> watched) {
		advance(state, Math.min(toTick, state.lastTick + Time.DAY), watched);
	}

	public void advance(CivWorldState state, long toTick) {
		advance(state, toTick, village -> false);
	}

	public void advance(CivWorldState state, long toTick, Predicate<Village> watched) {
		if (toTick <= state.lastTick) {
			return;
		}
		List<Village> all = state.villages.stream()
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		long trainTick = state.lastTick;
		boolean live = toTick - state.lastTick == 1;
		WorkBudget battleWork = WorkBudget.ofFighterSteps(live ? LIVE_BATTLE_WORK : JUMP_BATTLE_WORK);
		long tick = (state.lastTick / STEP_TICKS + 1) * STEP_TICKS;
		for (; tick <= toTick; tick += STEP_TICKS) {
			if (tick % Time.DAY == 0) {
				long day = Time.day(tick);
				List<Kingdom> sortedKingdoms = state.kingdoms.stream()
					.sorted(Comparator.comparingInt(k -> k.id))
					.toList();
				sortedKingdoms.forEach(k -> Reputation.decay(k, day, config));
				Gunsmith.forgetTheDead(state);
				Claims.followParents(state);
				Claims.settle(state);
				OutpostLinks.refresh(state);
				Relations.daily(state, landNews.get().borders());
				Peace.daily(state, day);
				KingPeace.daily(state, battleRules.get().catalog(), day);
				WarMood.daily(state, config, day);
				Occupation.daily(state);
				PortalLinks.daily(state, netherRoadSize.get());
				Sieges.daily(state, topics.get(), config, tick);
				SiegeSupply.daily(state, config, tick);
				KingOrders.daily(state, day, config, kingdomSettings, topics.get(), landNews.get(), railSettings,
					battleRules.get().catalog(), playerPlaces);
				for (Kingdom k : sortedKingdoms) {
					Revolt.daily(state, k);
				}
				all = state.villages.stream()
					.sorted(Comparator.comparingInt(v -> v.id))
					.toList();
			}
			RailDeals.step(state, railSettings, tick);
			Trains.advance(state, trainTick, tick, config, railSettings, live);
			trainTick = tick;
			RailOrders.startOrders(state, railSettings);
			RailProgress.release(state);
			if (tick % Time.DAY == 0) {
				RailProgress.assignMissing(state, railSettings);
			}
			Set<Integer> presentVillages = state.villages.stream().map(v -> v.id).collect(Collectors.toSet());
			for (Village v : all) {
				if (!presentVillages.contains(v.id)) {
					continue;
				}
				continuousStep(state, v, watched);
				if (tick % Time.DAY == 0) {
					refreshRadius(v, config);
					v.workedBuildings.clear();
					Professions.restore(v,Time.day(tick), kingdomSettings.lostProfessionDays());
					Village payer = Claims.payer(state, v).orElse(v);
					if (v.kind == VillageKind.OUTPOST) {
						CampStep.daily(payer, v);
					} else {
						TownWork.daily(v);
					}
					Complexes.daily(state, v, config);
					StationTowns.daily(state, v, Time.day(tick));
					v.factoryShare = Occupation.factoryShare(state, v, Time.day(tick));
					DailyStep.run(v, payer, config, new NameGenerator(v.seed), Time.day(tick),
						servicesMissing(state, v), energySources.get());
					Sieges.takeTheHarvest(state, v, config);
					WarChest.collect(state, v, payer);
					ArsenalStep.run(v);
					AmmunitionStep.daily(v, config.refineryWoodReserve());
					Gunsmith.daily(state, gunsmithShop.get(), v, Time.day(tick));
				}
			}
			LinkStep.run(state, tick - STEP_TICKS, tick);
			Raids.step(state, routePlanner);
			if (tick % Time.DAY == 0) {
				WaterSupply.daily(state);
			ArmyLife.daily(state, battleRules.get(), tick);
				Raids.daily(state, routePlanner);
				KingWar.daily(state, config, battleRules.get().catalog(), topics.get(), playerPlaces, routePlanner,
					Time.day(tick));
			}
			Commander.step(state, battleRules.get().catalog(), battleRules.get().strategies(), playerPlaces, tick,
				STEP_TICKS);
			Landings.step(state, battleRules.get(), routePlanner, tick, STEP_TICKS);
			if (tick % Radar.LOOK_TICKS == 0) {
				Radar.step(state, battleRules.get().catalog(), routePlanner.ground(), tick);
			}
			ArmyLife.step(state, battleRules.get(), tick, STEP_TICKS);
			TrainMarch.step(state, railSettings);
			SeaBattles.step(state, battleRules.get(), tick / STEP_TICKS);
			Encounters.step(state, battleRules.get(), battleRules.get().catalog().era(EraType.START).garrison(),
				tick / STEP_TICKS);
			Battles.advance(state, battleRules.get(), tick / STEP_TICKS, battleWork);
			Messages.advance(state, battleRules.get().catalog(), playerPlaces, tick, STEP_TICKS);
			CutOffNews.step(state, tick);
			TownHallClock.advance(state, topics.get(), playerPlaces, tick, STEP_TICKS, live);
			for (Vote.Outcome outcome : Votes.step(state, tick, clock.getAsLong())) {
				Votes.tellMembers(state, outcome, tick);
			}
			Armies.removeDeadLinks(state);
			ResearchNotices.step(state, topics.get(), STEP_TICKS);
		}
		Battles.advance(state, battleRules.get(), toTick / STEP_TICKS, battleWork);
		Trains.advance(state, trainTick, toTick, config, railSettings, live);
		state.lastTick = toTick;
	}

	private double approvalTarget(CivWorldState state, Village village) {
		ServiceInputs in = serviceInputs(state, village);
		return village.approval.target(village, config, in.playerRuled(), in.daysSinceCrown(), in.railToAnother());
	}

	private boolean servicesMissing(CivWorldState state, Village village) {
		ServiceInputs in = serviceInputs(state, village);
		return !PublicServices.missing(village, config, in.playerRuled(), in.daysSinceCrown(), in.railToAnother())
			.isEmpty();
	}

	private ServiceInputs serviceInputs(CivWorldState state, Village village) {
		Optional<Kingdom> kingdom = Kingdoms.of(state, village.id);
		boolean ruled = kingdom.map(Kingdom::playerRuled).orElse(false);
		long daysSinceCrown = kingdom.filter(Kingdom::playerRuled)
			.map(k -> Time.day(state.lastTick) - k.crownedDay)
			.orElse(0L);
		return new ServiceInputs(ruled, daysSinceCrown, PublicServices.connectedByRail(state, village));
	}

	private record ServiceInputs(boolean playerRuled, long daysSinceCrown, boolean railToAnother) {
	}

	private void continuousStep(CivWorldState state, Village village, Predicate<Village> watched) {
		village.approval.drift(approvalTarget(state, village), config);
		long builders = village.citizens.stream().filter(Citizen::townBuilder).count();
		double perBuilder = config.labourPerBuilderStep() * (0.5 + village.approval.value() / 100) * labourMultiplier;
		work(village, builders * perBuilder, watched.test(village));
		RailProgress.step(state, village, perBuilder, railSettings);
	}

	void work(Village village, double labour, boolean watched) {
		if (village.constructionQueue.isEmpty() || (watched && village.backlog.size() >= WATCHED_BACKLOG)) {
			return;
		}
		ConstructionJob job = village.constructionQueue.get(0);
		village.backlog.addAll(job.addLabour(labour));
		if (job.done() && (!watched || village.backlog.isEmpty())) {
			village.constructionQueue.remove(0);
			complete(village, job);
		}
	}

	private void complete(Village village, ConstructionJob job) {
		int id = job.target.id();
		long keptCapacity = job.type == ConstructionJob.Type.DEMOLISH ? 0 : village.stockpile.capacity();
		village.buildings.removeIf(b -> b.id() == id);
		village.buildingEffects.remove(id);
		if (job.type != ConstructionJob.Type.DEMOLISH) {
			village.buildings.add(job.target);
			village.buildingEffects.put(id, job.effects);
			village.unstocked.add(id);
		} else {
			village.unstocked.remove(id);
			village.citizens.stream()
				.filter(c -> Integer.valueOf(id).equals(c.homeBuildingId))
				.forEach(c -> c.homeBuildingId = null);
		}
		applyEffects(village, config, keptCapacity);
		Homes.assign(village);
		Staffing.assign(village);
		village.log(job.target.definitionId() + (job.type == ConstructionJob.Type.DEMOLISH ? " demolished" : " finished"));
	}

	private static void refreshRadius(Village village, SimConfig config) {
		if (!village.kind.has(VillageKind.Trait.GROWS_WITH_BUILDINGS)) {
			return;
		}
		int radius = village.buildingEffects.values().stream().mapToInt(Effects::buildRadius).max().orElse(0);
		int forTheStation = Stations.needsRoom(village) && Stations.isBuiltOrOrdered(village)
			? config.outpostStationRadius() : 0;
		village.buildRadius = Math.max(Math.max(config.initialBuildRadius(), radius), forTheStation);
	}

	public static void applyEffects(Village village, SimConfig config) {
		applyEffects(village, config, 0);
	}

	public static void applyEffects(Village village, SimConfig config, long keptCapacity) {
		refreshRadius(village, config);
		village.stockpile.setCapacity(
			Math.max(keptCapacity, config.stockpileBaseCapacity() + BuildingEffects.storage(village)));
	}
}
