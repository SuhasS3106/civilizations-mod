package io.github.suhass3106.civilizations.persist;

import com.mojang.datafixers.util.Pair;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.Approval;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.ExploredChunks;
import io.github.suhass3106.civilizations.sim.FlagSite;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimClock;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Treasury;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.construction.WorkKind;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.Personality;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.military.Role;
import java.util.EnumMap;
import java.util.EnumSet;
import io.github.suhass3106.civilizations.sim.military.MilitaryState;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.LongStream;

public final class StateCodecs {
	static <E extends Enum<E>> Codec<E> enumCodec(Class<E> type) {
		return Codec.STRING.comapFlatMap(name -> {
			for (E constant : type.getEnumConstants()) {
				if (constant.name().toLowerCase(Locale.ROOT).equals(name)) {
					return DataResult.success(constant);
				}
			}
			return DataResult.error(() -> "Unknown " + type.getSimpleName() + ": " + name);
		}, constant -> constant.name().toLowerCase(Locale.ROOT));
	}

	public static <T> Codec<T> strict(Codec<T> codec) {
		Decoder<T> decoder = new Decoder<>() {
			@Override
			public <O> DataResult<Pair<T, O>> decode(DynamicOps<O> ops, O input) {
				DataResult<Pair<T, O>> result = codec.decode(ops, input);
				return result.error()
					.<DataResult<Pair<T, O>>>map(error -> DataResult.error(error::message))
					.orElse(result);
			}
		};
		return Codec.of(codec, decoder);
	}

	private static <K, V> Codec<Map<K, V>> entries(Codec<K> keyCodec, Codec<V> valueCodec) {
		Codec<Map.Entry<K, V>> entry = RecordCodecBuilder.create(i -> i.group(
			keyCodec.fieldOf("key").forGetter(Map.Entry::getKey),
			valueCodec.fieldOf("value").forGetter(Map.Entry::getValue)
		).apply(i, Map::entry));
		return entry.listOf().xmap(list -> {
			Map<K, V> map = new LinkedHashMap<>();
			list.forEach(e -> map.put(e.getKey(), e.getValue()));
			return map;
		}, map -> new ArrayList<>(map.entrySet()));
	}

	private static <T> Codec<Set<T>> setOf(Codec<T> element, Comparator<T> order) {
		return element.listOf().xmap(LinkedHashSet::new, set -> set.stream().sorted(order).toList());
	}

	public static final Codec<Pos> POS = Codec.INT.listOf().comapFlatMap(list -> list.size() == 3
		? DataResult.success(new Pos(list.get(0), list.get(1), list.get(2)))
		: DataResult.error(() -> "Position needs 3 numbers"), pos -> List.of(pos.x(), pos.y(), pos.z()));

	private static final Codec<UUID> UUID_TEXT = Codec.STRING.comapFlatMap(text -> {
		try {
			return DataResult.success(UUID.fromString(text));
		} catch (IllegalArgumentException e) {
			return DataResult.error(() -> "Bad id: " + text);
		}
	}, UUID::toString);

	public static final Codec<PlayerRef> PLAYER = UUID_TEXT.xmap(PlayerRef::new, PlayerRef::id);

	public static final Codec<Citizen> CITIZEN = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(c -> c.id),
		Codec.STRING.fieldOf("name").forGetter(c -> c.name),
		Codec.BOOL.optionalFieldOf("child", false).forGetter(c -> c.child),
		Codec.BOOL.optionalFieldOf("nitwit", false).forGetter(c -> c.nitwit),
		enumCodec(Job.class).optionalFieldOf("job", Job.IDLE).forGetter(c -> c.job),
		enumCodec(Job.class).optionalFieldOf("jobOverride").forGetter(c -> Optional.ofNullable(c.jobOverride)),
		Codec.INT.optionalFieldOf("homeBuildingId").forGetter(c -> Optional.ofNullable(c.homeBuildingId)),
		Codec.BOOL.optionalFieldOf("dead", false).forGetter(c -> c.dead),
		Codec.BOOL.optionalFieldOf("striking", false).forGetter(c -> c.striking),
		Codec.STRING.optionalFieldOf("variant", "minecraft:plains").forGetter(c -> c.variant),
		Codec.STRING.optionalFieldOf("trade_data").forGetter(c -> Optional.ofNullable(c.tradeData)),
		Codec.INT.optionalFieldOf("child_days_left", 0).forGetter(c -> c.childDaysLeft),
		Codec.INT.optionalFieldOf("rail_edge_id").forGetter(c -> Optional.ofNullable(c.railEdgeId)),
		Codec.STRING.optionalFieldOf("profession").forGetter(c -> Optional.ofNullable(c.profession)),
		Codec.INT.optionalFieldOf("workplace_id").forGetter(c -> Optional.ofNullable(c.workplaceId)),
		Codec.INT.optionalFieldOf("workplace_override").forGetter(c -> Optional.ofNullable(c.workplaceOverride))
	).apply(i, (id, name, child, nitwit, job, jobOverride, home, dead, striking, variant, tradeData, childDays,
			railEdge, profession, workplaceId, workplaceOverride) -> {
		Citizen c = new Citizen(id, name, child, nitwit);
		c.job = job;
		c.jobOverride = jobOverride.orElse(null);
		c.homeBuildingId = home.orElse(null);
		c.dead = dead;
		c.striking = striking;
		c.variant = variant;
		c.profession = profession.orElse(null);
		c.tradeData = tradeData.orElse(null);
		c.childDaysLeft = childDays;
		c.railEdgeId = railEdge.orElse(null);
		c.workplaceId = workplaceId.orElse(null);
		c.workplaceOverride = workplaceOverride.orElse(null);
		return c;
	}));

	public static final Codec<Building> BUILDING = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(Building::id),
		Codec.STRING.fieldOf("definitionId").forGetter(Building::definitionId),
		Codec.INT.optionalFieldOf("level", 1).forGetter(Building::level),
		POS.fieldOf("origin").forGetter(Building::origin),
		Codec.INT.optionalFieldOf("rotation", 0).forGetter(Building::rotation),
		setOf(POS, Comparator.comparingInt(Pos::x).thenComparingInt(Pos::y).thenComparingInt(Pos::z))
			.optionalFieldOf("footprint", Set.of()).forGetter(Building::footprint),
		Codec.INT.optionalFieldOf("beds", 0).forGetter(Building::beds),
		Codec.INT.optionalFieldOf("jobSlots", 0).forGetter(Building::jobSlots),
		Codec.STRING.optionalFieldOf("model", Building.UNKNOWN_MODEL).forGetter(Building::model)
	).apply(i, Building::new));

	public static final Codec<WorkItem> WORK_ITEM = RecordCodecBuilder.create(i -> i.group(
		enumCodec(WorkKind.class).fieldOf("kind").forGetter(WorkItem::kind),
		POS.fieldOf("pos").forGetter(WorkItem::pos),
		Codec.STRING.fieldOf("targetBlock").forGetter(WorkItem::targetBlock),
		Codec.STRING.optionalFieldOf("expectedBlock").forGetter(w -> Optional.ofNullable(w.expectedBlock())),
		Codec.DOUBLE.optionalFieldOf("labour", 0.0).forGetter(WorkItem::labour)
	).apply(i, (kind, pos, target, expected, labour) ->
		new WorkItem(kind, pos, target, expected.orElse(null), labour)));

	public static final Codec<ConstructionJob> JOB = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(j -> j.id),
		enumCodec(ConstructionJob.Type.class).fieldOf("type").forGetter(j -> j.type),
		BUILDING.fieldOf("target").forGetter(j -> j.target),
		DefinitionCodecs.EFFECTS.optionalFieldOf("effects", Effects.NONE).forGetter(j -> j.effects),
		WORK_ITEM.listOf().optionalFieldOf("items", List.of()).forGetter(ConstructionJob::items),
		Codec.DOUBLE.optionalFieldOf("labour", 0.0).forGetter(ConstructionJob::labour),
		Codec.INT.optionalFieldOf("nextIndex", 0).forGetter(ConstructionJob::nextIndex),
		DefinitionCodecs.COST.listOf().optionalFieldOf("paid", List.of()).forGetter(ConstructionJob::paid)
	).apply(i, ConstructionJob::restore));

	private static final Codec<Approval.Event> APPROVAL_EVENT = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.fieldOf("amount").forGetter(Approval.Event::amount),
		Codec.INT.fieldOf("daysLeft").forGetter(Approval.Event::daysLeft),
		Codec.INT.fieldOf("totalDays").forGetter(Approval.Event::totalDays)
	).apply(i, Approval.Event::new));

	public static final Codec<Approval> APPROVAL = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.optionalFieldOf("value", 50.0).forGetter(Approval::value),
		Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).optionalFieldOf("factors", Map.of())
			.forGetter(Approval::factors),
		Codec.unboundedMap(Codec.STRING, APPROVAL_EVENT).optionalFieldOf("events", Map.of())
			.forGetter(Approval::events)
	).apply(i, Approval::restore));

	public static final Codec<Stockpile> STOCKPILE = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.optionalFieldOf("capacity", SimConfig.defaults().stockpileBaseCapacity())
			.forGetter(Stockpile::capacity),
		Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("counts", Map.of())
			.forGetter(Stockpile::counts)
	).apply(i, Stockpile::restore));

	private static final Codec<Treasury> TREASURY = Codec.LONG.comapFlatMap(balance -> {
		if (balance < 0) {
			return DataResult.error(() -> "Negative treasury: " + balance);
		}
		Treasury t = new Treasury();
		t.deposit(balance);
		return DataResult.success(t);
	}, Treasury::balance);

	private static final Codec<DayAccount> DAY_ACCOUNT = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.fieldOf("day").forGetter(DayAccount::day),
		Codec.LONG.fieldOf("taxes").forGetter(DayAccount::taxes),
		Codec.LONG.fieldOf("levy").forGetter(DayAccount::levy),
		Codec.LONG.fieldOf("wagesOwed").forGetter(DayAccount::wagesOwed),
		Codec.LONG.fieldOf("upkeepOwed").forGetter(DayAccount::upkeepOwed),
		Codec.LONG.fieldOf("paid").forGetter(DayAccount::paid),
		Codec.LONG.fieldOf("foodProduced").forGetter(DayAccount::foodProduced),
		Codec.LONG.fieldOf("foodEaten").forGetter(DayAccount::foodEaten)
	).apply(i, DayAccount::new));

	private record VillageCore(int id, String name, Pos centre, long seed, int buildRadius,
			double taxRate, long food, int nextId, boolean autoGrowth, Optional<Need> need,
			Optional<Integer> growthJob, Optional<String> siteKey, List<String> guaranteedProfessions,
			Map<String, Long> missingSince, List<Long> golemDeathDays, VillageExtras link) {
		static VillageCore of(Village v) {
			return new VillageCore(v.id, v.name, v.centre, v.seed, v.buildRadius, v.taxRate, v.food,
				v.nextId, v.autoGrowth, Optional.ofNullable(v.need), Optional.ofNullable(v.growthJobId),
				Optional.ofNullable(v.siteKey), v.guaranteedProfessions, v.missingSince, v.golemDeathDays,
				VillageExtras.of(v));
		}
	}

	private record VillageHoldings(Approval approval,
			Treasury treasury, Stockpile stockpile, List<Citizen> citizens, Map<Job, Integer> jobTargets,
			List<Building> buildings, List<ConstructionJob> constructionQueue, List<WorkItem> backlog,
			List<Pos> scaffolding, Map<Integer, Effects> buildingEffects, List<String> chronicle,
			List<DayAccount> ledger, List<Integer> unstocked, double factoryShare) {
		static VillageHoldings of(Village v) {
			return new VillageHoldings(v.approval, v.treasury, v.stockpile, v.citizens,
				v.jobTargets, v.buildings, v.constructionQueue, v.backlog, List.copyOf(v.scaffolding),
				v.buildingEffects, List.copyOf(v.chronicle), List.copyOf(v.ledger), List.copyOf(v.unstocked),
				v.factoryShare);
		}
	}

	private record VillageExtras(VillageKind kind, Optional<Integer> parentId, Optional<String> districtKey,
			Optional<ResourceLands.Resource> resource, long energy, StationTowns.Stage stage, int goodsMoved,
			int idleDays, int growthPoints, Map<UUID, Pos> golems, String wantedBuilding, List<Integer> poweredBuildings,
			boolean walled, Map<String, Long> noPlaceSince, List<Integer> workedBuildings, List<Pos> paths) {
		static VillageExtras of(Village v) {
			return new VillageExtras(v.kind, Optional.ofNullable(v.parentId), Optional.ofNullable(v.districtKey),
				Optional.ofNullable(v.resource), v.energy, v.stage, v.goodsMovedThisWeek, v.idleDays, v.growthPoints,
				v.golems, v.wantedBuilding, List.copyOf(v.poweredBuildings), v.walled, v.noPlaceSince,
				List.copyOf(v.workedBuildings), List.copyOf(v.paths));
		}
	}

	private static final MapCodec<VillageExtras> VILLAGE_EXTRAS = RecordCodecBuilder.mapCodec(i -> i.group(
		enumCodec(VillageKind.class).optionalFieldOf("kind", VillageKind.SETTLEMENT).forGetter(VillageExtras::kind),
		Codec.INT.optionalFieldOf("parent_id").forGetter(VillageExtras::parentId),
		Codec.STRING.optionalFieldOf("district_key").forGetter(VillageExtras::districtKey),
		enumCodec(ResourceLands.Resource.class).optionalFieldOf("resource").forGetter(VillageExtras::resource),
		Codec.LONG.optionalFieldOf("energy", 0L).forGetter(VillageExtras::energy),
		enumCodec(StationTowns.Stage.class).optionalFieldOf("stage", StationTowns.Stage.OUTPOST).forGetter(VillageExtras::stage),
		Codec.INT.optionalFieldOf("goods_moved", 0).forGetter(VillageExtras::goodsMoved),
		Codec.INT.optionalFieldOf("idle_days", 0).forGetter(VillageExtras::idleDays),
		Codec.INT.optionalFieldOf("growth_points", 0).forGetter(VillageExtras::growthPoints),
		Codec.unboundedMap(UUID_TEXT, POS).optionalFieldOf("golems", Map.of()).forGetter(VillageExtras::golems),
		Codec.STRING.optionalFieldOf("wanted_building", "").forGetter(VillageExtras::wantedBuilding),
		Codec.INT.listOf().optionalFieldOf("powered_buildings", List.of()).forGetter(VillageExtras::poweredBuildings),
		Codec.BOOL.optionalFieldOf("walled", false).forGetter(VillageExtras::walled),
		Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("no_place_since", Map.of())
			.forGetter(VillageExtras::noPlaceSince),
		Codec.INT.listOf().optionalFieldOf("worked_buildings", List.of()).forGetter(VillageExtras::workedBuildings),
		POS.listOf().optionalFieldOf("paths", List.of()).forGetter(VillageExtras::paths)
	).apply(i, VillageExtras::new));

	private static final MapCodec<VillageCore> VILLAGE_CORE = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(VillageCore::id),
		Codec.STRING.fieldOf("name").forGetter(VillageCore::name),
		POS.fieldOf("centre").forGetter(VillageCore::centre),
		Codec.LONG.fieldOf("seed").forGetter(VillageCore::seed),
		Codec.INT.optionalFieldOf("buildRadius", 0).forGetter(VillageCore::buildRadius),
		Codec.DOUBLE.optionalFieldOf("taxRate", 1.0).forGetter(VillageCore::taxRate),
		Codec.LONG.optionalFieldOf("food", 0L).forGetter(VillageCore::food),
		Codec.INT.optionalFieldOf("nextId", 1).forGetter(VillageCore::nextId),
		Codec.BOOL.optionalFieldOf("auto_growth", false).forGetter(VillageCore::autoGrowth),
		enumCodec(Need.class).optionalFieldOf("need").forGetter(VillageCore::need),
		Codec.INT.optionalFieldOf("growth_job").forGetter(VillageCore::growthJob),
		Codec.STRING.optionalFieldOf("site_key").forGetter(VillageCore::siteKey),
		Codec.STRING.listOf().optionalFieldOf("guaranteed_professions", List.of())
			.forGetter(VillageCore::guaranteedProfessions),
		Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("missing_since", Map.of())
			.forGetter(VillageCore::missingSince),
		Codec.LONG.listOf().optionalFieldOf("golem_death_days", List.of()).forGetter(VillageCore::golemDeathDays),
		VILLAGE_EXTRAS.forGetter(VillageCore::link)
	).apply(i, VillageCore::new));

	private static final MapCodec<VillageHoldings> VILLAGE_HOLDINGS = RecordCodecBuilder.mapCodec(i -> i.group(
		APPROVAL.optionalFieldOf("approval", new Approval()).forGetter(VillageHoldings::approval),
		TREASURY.optionalFieldOf("treasury", new Treasury()).forGetter(VillageHoldings::treasury),
		STOCKPILE.optionalFieldOf("stockpile", new Stockpile(SimConfig.defaults().stockpileBaseCapacity()))
			.forGetter(VillageHoldings::stockpile),
		CITIZEN.listOf().optionalFieldOf("citizens", List.of()).forGetter(VillageHoldings::citizens),
		entries(enumCodec(Job.class), Codec.INT).optionalFieldOf("jobTargets", Map.of())
			.forGetter(VillageHoldings::jobTargets),
		BUILDING.listOf().optionalFieldOf("buildings", List.of()).forGetter(VillageHoldings::buildings),
		JOB.listOf().optionalFieldOf("constructionQueue", List.of())
			.forGetter(VillageHoldings::constructionQueue),
		WORK_ITEM.listOf().optionalFieldOf("backlog", List.of()).forGetter(VillageHoldings::backlog),
		POS.listOf().optionalFieldOf("scaffolding", List.of()).forGetter(VillageHoldings::scaffolding),
		entries(Codec.INT, DefinitionCodecs.EFFECTS).optionalFieldOf("buildingEffects", Map.of())
			.forGetter(VillageHoldings::buildingEffects),
		Codec.STRING.listOf().optionalFieldOf("chronicle", List.of()).forGetter(VillageHoldings::chronicle),
		DAY_ACCOUNT.listOf().optionalFieldOf("ledger", List.of()).forGetter(VillageHoldings::ledger),
		Codec.INT.listOf().optionalFieldOf("unstocked", List.of()).forGetter(VillageHoldings::unstocked),
		Codec.DOUBLE.optionalFieldOf("factory_share", 1.0).forGetter(VillageHoldings::factoryShare)
	).apply(i, VillageHoldings::new));

	private static Village assemble(VillageCore core, VillageHoldings holdings) {
		Village v = new Village(core.id(), core.name(), core.centre(), core.seed());
		v.buildRadius = core.buildRadius();
		v.taxRate = core.taxRate();
		v.food = core.food();
		v.nextId = core.nextId();
		v.autoGrowth = core.autoGrowth();
		v.need = core.need().orElse(null);
		v.growthJobId = core.growthJob().orElse(null);
		v.siteKey = core.siteKey().orElse(null);
		v.kind = core.link().kind();
		v.parentId = core.link().parentId().orElse(null);
		v.districtKey = core.link().districtKey().orElse(null);
		v.resource = core.link().resource().orElse(null);
		v.energy = core.link().energy();
		v.stage = core.link().stage();
		v.goodsMovedThisWeek = core.link().goodsMoved();
		v.idleDays = core.link().idleDays();
		v.growthPoints = core.link().growthPoints();
		v.wantedBuilding = core.link().wantedBuilding();
		v.golems.putAll(core.link().golems());
		v.poweredBuildings.addAll(core.link().poweredBuildings());
		v.workedBuildings.addAll(core.link().workedBuildings());
		v.paths.addAll(core.link().paths());
		v.walled = core.link().walled();
		v.noPlaceSince.putAll(core.link().noPlaceSince());
		v.guaranteedProfessions.addAll(core.guaranteedProfessions());
		v.missingSince.putAll(core.missingSince());
		v.golemDeathDays.addAll(core.golemDeathDays());
		v.approval = holdings.approval().copy();
		v.treasury = holdings.treasury().copy();
		v.stockpile = holdings.stockpile().copy();
		v.citizens.addAll(holdings.citizens());
		v.jobTargets.putAll(holdings.jobTargets());
		v.buildings.addAll(holdings.buildings());
		v.constructionQueue.addAll(holdings.constructionQueue());
		v.backlog.addAll(holdings.backlog());
		v.scaffolding.addAll(holdings.scaffolding());
		v.buildingEffects.putAll(new TreeMap<>(holdings.buildingEffects()));
		holdings.chronicle().forEach(v::log);
		holdings.ledger().forEach(v::recordDay);
		v.unstocked.addAll(holdings.unstocked());
		v.factoryShare = holdings.factoryShare();
		return v;
	}

	public static final Codec<Village> VILLAGE = RecordCodecBuilder.create(i -> i.group(
		VILLAGE_CORE.forGetter(VillageCore::of),
		VILLAGE_HOLDINGS.forGetter(VillageHoldings::of)
	).apply(i, StateCodecs::assemble));

	private static final Codec<Banner.Layer> BANNER_LAYER = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("pattern").forGetter(Banner.Layer::pattern),
		Codec.INT.fieldOf("colour").forGetter(Banner.Layer::colour)
	).apply(i, Banner.Layer::new));

	public static final Codec<Banner> BANNER = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("base", 0xA6ACAF).forGetter(Banner::base),
		BANNER_LAYER.listOf().optionalFieldOf("layers", List.of()).forGetter(Banner::layers)
	).apply(i, Banner::new));

	private static final MapCodec<Kingdom> KINGDOM_CORE = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(k -> k.id),
		PLAYER.listOf().optionalFieldOf("rulers", List.of()).forGetter(k -> k.rulers),
		Codec.STRING.optionalFieldOf("governance", "monarchy").forGetter(k -> k.governance),
		Codec.STRING.optionalFieldOf("era", EraType.START).forGetter(k -> k.era),
		Codec.INT.listOf().optionalFieldOf("villageIds", List.of()).forGetter(k -> k.villageIds),
		Codec.STRING.optionalFieldOf("name", "").forGetter(k -> k.name),
		Codec.INT.optionalFieldOf("colour", 0).forGetter(k -> k.colour),
		BANNER.optionalFieldOf("banner", Banner.EMPTY).forGetter(k -> k.banner),
		Codec.INT.optionalFieldOf("npc_king_id").forGetter(k -> Optional.ofNullable(k.npcKingId)),
		Codec.INT.optionalFieldOf("capital_id", 0).forGetter(k -> k.capitalId),
		Codec.STRING.optionalFieldOf("site_cell").forGetter(k -> Optional.ofNullable(k.siteCell)),
		entries(PLAYER, Codec.INT).optionalFieldOf("reputation", Map.of()).forGetter(k -> k.reputation),
		entries(PLAYER, Codec.LONG).optionalFieldOf("last_contact", Map.of()).forGetter(k -> k.lastContact),
		setOf(PLAYER, Comparator.comparing(PlayerRef::id)).optionalFieldOf("heroes", Set.of()).forGetter(k -> k.heroes),
		setOf(PLAYER, Comparator.comparing(PlayerRef::id)).optionalFieldOf("exiles", Set.of()).forGetter(k -> k.exiles),
		Codec.LONG.optionalFieldOf("crowned_day", 0L).forGetter(k -> k.crownedDay)
	).apply(i, (id, rulers, governance, era, villageIds, name, colour, banner, npcKing, capital, siteCell,
			reputation, lastContact, heroes, exiles, crownedDay) -> {
		Kingdom k = new Kingdom(id);
		k.rulers.addAll(rulers);
		k.governance = governance;
		k.era = era;
		k.villageIds.addAll(villageIds);
		k.name = name;
		k.colour = colour;
		k.banner = banner;
		k.npcKingId = npcKing.orElse(null);
		k.capitalId = capital;
		k.siteCell = siteCell.orElse(null);
		k.reputation.putAll(reputation);
		k.lastContact.putAll(lastContact);
		k.heroes.addAll(heroes);
		k.exiles.addAll(exiles);
		k.crownedDay = crownedDay;
		return k;
	}));

	private record Diplomacy(Personality personality, Map<Integer, Integer> relations,
		Map<Integer, Map<String, Integer>> events, long lastFlagDay, long lastLineDay, Set<String> heldCells,
		int unrestDays, List<String> pendingNotices) {
	}

	private static final MapCodec<Diplomacy> DIPLOMACY = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.STRING.xmap(Personality::valueOf, Personality::name).optionalFieldOf("personality", Personality.DEFENSIVE)
			.forGetter(d -> d.personality),
		entries(Codec.INT, Codec.INT).optionalFieldOf("relations", Map.of()).forGetter(d -> d.relations),
		entries(Codec.INT, Codec.unboundedMap(Codec.STRING, Codec.INT)).optionalFieldOf("relation_events", Map.of())
			.forGetter(d -> d.events),
		Codec.LONG.optionalFieldOf("last_flag_day", Long.MIN_VALUE / 2).forGetter(d -> d.lastFlagDay),
		Codec.LONG.optionalFieldOf("last_line_day", Long.MIN_VALUE / 2).forGetter(d -> d.lastLineDay),
		setOf(Codec.STRING, Comparator.naturalOrder()).optionalFieldOf("held_cells", Set.of()).forGetter(d -> d.heldCells),
		Codec.INT.optionalFieldOf("unrest_days", 0).forGetter(d -> d.unrestDays),
		Codec.STRING.listOf().optionalFieldOf("pending_notices", List.of()).forGetter(d -> d.pendingNotices)
	).apply(i, Diplomacy::new));

	private record Membership(Map<Role, List<Right>> roleRights, Map<PlayerRef, Long> memberLastSeen,
			Map<PlayerRef, Long> invitations, boolean rulerDecidesAlone, long offlineGraceUntil) {
	}

	private static final Codec<Pair<Role, List<Right>>> ROLE_RIGHTS_ENTRY = RecordCodecBuilder.create(i -> i.group(
		enumCodec(Role.class).fieldOf("role").forGetter(Pair::getFirst),
		enumCodec(Right.class).listOf().optionalFieldOf("rights", List.of()).forGetter(Pair::getSecond)
	).apply(i, Pair::of));

	private static final Codec<Pair<PlayerRef, Long>> PLAYER_LONG_ENTRY = RecordCodecBuilder.create(i -> i.group(
		PLAYER.fieldOf("player").forGetter(Pair::getFirst),
		Codec.LONG.fieldOf("value").forGetter(Pair::getSecond)
	).apply(i, Pair::of));

	private static final com.mojang.serialization.MapCodec<Membership> MEMBERSHIP = RecordCodecBuilder.mapCodec(i -> i.group(
		ROLE_RIGHTS_ENTRY.listOf().optionalFieldOf("role_rights", List.of()).forGetter(m -> m.roleRights().entrySet().stream()
			.map(e -> Pair.of(e.getKey(), e.getValue())).toList()),
		PLAYER_LONG_ENTRY.listOf().optionalFieldOf("member_last_seen", List.of()).forGetter(m -> m.memberLastSeen().entrySet().stream()
			.map(e -> Pair.of(e.getKey(), e.getValue())).toList()),
		PLAYER_LONG_ENTRY.listOf().optionalFieldOf("invitations", List.of()).forGetter(m -> m.invitations().entrySet().stream()
			.map(e -> Pair.of(e.getKey(), e.getValue())).toList()),
		Codec.BOOL.optionalFieldOf("ruler_decides_alone", false).forGetter(Membership::rulerDecidesAlone),
		Codec.LONG.optionalFieldOf("offline_grace_until", 0L).forGetter(Membership::offlineGraceUntil)
	).apply(i, (rr, seen, inv, alone, grace) -> {
		Map<Role, List<Right>> rights = new EnumMap<>(Role.class);
		rr.forEach(p -> rights.put(p.getFirst(), p.getSecond()));
		Map<PlayerRef, Long> seenMap = new HashMap<>();
		seen.forEach(p -> seenMap.put(p.getFirst(), p.getSecond()));
		Map<PlayerRef, Long> invMap = new HashMap<>();
		inv.forEach(p -> invMap.put(p.getFirst(), p.getSecond()));
		return new Membership(rights, seenMap, invMap, alone, grace);
	}));

	public static final Codec<Kingdom> KINGDOM = Codec.mapPair(Codec.mapPair(KINGDOM_CORE, DIPLOMACY), MEMBERSHIP).codec().xmap(
		pair -> {
			Kingdom k = pair.getFirst().getFirst();
			Diplomacy d = pair.getFirst().getSecond();
			Membership m = pair.getSecond();
			k.personality = d.personality();
			k.relations.putAll(d.relations());
			d.events().forEach((id, events) -> k.relationEvents.put(id, new HashMap<>(events)));
			k.lastFlagDay = d.lastFlagDay();
			k.lastLineDay = d.lastLineDay();
			k.heldCells.addAll(d.heldCells());
			k.unrestDays = d.unrestDays();
			k.pendingNotices.addAll(d.pendingNotices());
			m.roleRights().forEach((role, list) -> k.roleRights.put(role, list.isEmpty() ? EnumSet.noneOf(Right.class) : EnumSet.copyOf(list)));
			k.memberLastSeen.putAll(m.memberLastSeen());
			k.invitations.putAll(m.invitations());
			k.rulerDecidesAlone = m.rulerDecidesAlone();
			k.offlineGraceUntil = m.offlineGraceUntil();
			return k;
		},
		k -> {
			Map<Role, List<Right>> rr = new EnumMap<>(Role.class);
			k.roleRights.forEach((role, set) -> rr.put(role, List.copyOf(set)));
			return Pair.of(Pair.of(k, new Diplomacy(k.personality, k.relations, k.relationEvents, k.lastFlagDay,
				k.lastLineDay, k.heldCells, k.unrestDays, k.pendingNotices)),
				new Membership(rr, k.memberLastSeen, k.invitations, k.rulerDecidesAlone, k.offlineGraceUntil));
		});

	private static final Codec<Link.Shipment> SHIPMENT =RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("good").forGetter(Link.Shipment::good),
		Codec.LONG.fieldOf("amount").forGetter(Link.Shipment::amount),
		Codec.LONG.fieldOf("arrives_at").forGetter(Link.Shipment::arrivesAtTick)
	).apply(i, Link.Shipment::new));

	public static final Codec<Link> LINK = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("from").forGetter(l -> l.fromVillageId),
		Codec.INT.fieldOf("to").forGetter(l -> l.toVillageId),
		enumCodec(LinkKind.class).fieldOf("kind").forGetter(l -> l.kind),
		enumCodec(LinkState.class).fieldOf("state").forGetter(l -> l.state),
		Codec.INT.fieldOf("length").forGetter(l -> l.length),
		POS.listOf().optionalFieldOf("path", List.of()).forGetter(l -> l.path),
		SHIPMENT.listOf().optionalFieldOf("shipments", List.of()).forGetter(l -> l.shipments)
	).apply(i, (from, to, kind, state, length, path, shipments) -> {
		Link link = new Link(from, to, kind, state, length);
		link.path.addAll(path);
		link.shipments.addAll(shipments);
		return link;
	}));

	private static final Codec<FlagSite> FLAG_SITE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(FlagSite::id),
		Codec.INT.fieldOf("x").forGetter(FlagSite::x),
		Codec.INT.fieldOf("z").forGetter(FlagSite::z),
		Codec.INT.fieldOf("village").forGetter(FlagSite::villageId),
		PLAYER.optionalFieldOf("planter").forGetter(FlagSite::planter),
		Codec.BOOL.optionalFieldOf("settled", true).forGetter(FlagSite::settled)
	).apply(i, FlagSite::new));

	private static final Codec<ExploredChunks> EXPLORED_CHUNKS = RecordCodecBuilder.<ExploredChunks>create(i -> i.group(
		Codec.LONG_STREAM.fieldOf("chunks").forGetter(explored -> LongStream.of(explored.pack())),
		setOf(Codec.STRING, Comparator.naturalOrder()).optionalFieldOf("districts", Set.of())
			.forGetter(ExploredChunks::districts)
	).apply(i, (chunks, districts) -> ExploredChunks.unpack(chunks.toArray(), districts)));

	private static final Codec<CivWorldState> STATE_RECORD = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("schemaVersion").forGetter(s -> s.schemaVersion),
		Codec.INT.optionalFieldOf("worldPlanVersion", CivWorldState.WORLD_PLAN_VERSION)
			.forGetter(s -> s.worldPlanVersion),
		KINGDOM.listOf().optionalFieldOf("kingdoms", List.of()).forGetter(s -> s.kingdoms),
		VILLAGE.listOf().optionalFieldOf("villages", List.of()).forGetter(s -> s.villages),
		Codec.LONG.optionalFieldOf("lastTick", 0L).forGetter(s -> s.lastTick),
		Codec.lazyInitialized(() -> RailCodecs.NETWORK).optionalFieldOf("rail").forGetter(s -> Optional.of(s.rail)),
		Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("claimed_lands", Map.of())
			.forGetter(s -> s.claimedLands),
		entries(PLAYER, setOf(Codec.STRING, Comparator.naturalOrder())).optionalFieldOf("explored", Map.of())
			.forGetter(s -> s.explored),
		entries(PLAYER, EXPLORED_CHUNKS).optionalFieldOf("explored_chunks", Map.of()).forGetter(s -> s.exploredChunks),
		LINK.listOf().optionalFieldOf("links", List.of()).forGetter(s -> s.links),
		FLAG_SITE.listOf().optionalFieldOf("flags", List.of()).forGetter(s -> s.flags),
		Codec.lazyInitialized(() -> MilitaryCodecs.MILITARY).optionalFieldOf("military")
			.forGetter(s -> Optional.of(s.military)),
		Codec.INT.optionalFieldOf("last_kingdom_id", 0).forGetter(s -> s.lastKingdomId),
		Codec.INT.optionalFieldOf("last_village_id", 0).forGetter(s -> s.lastVillageId)
	).apply(i, (schemaVersion, worldPlanVersion, kingdoms, villages, lastTick, rail, claimedLands, explored,
			exploredChunks, links, flags, military, lastKingdomId, lastVillageId) -> {
		CivWorldState s = new CivWorldState();
		s.schemaVersion = schemaVersion;
		s.worldPlanVersion = worldPlanVersion;
		s.kingdoms.addAll(kingdoms);
		s.villages.addAll(villages);
		s.lastTick = lastTick;
		s.rail = rail.orElseGet(RailNetwork::new);
		s.claimedLands.putAll(claimedLands);
		explored.forEach((player, keys) -> s.explored.put(player, new HashSet<>(keys)));
		s.exploredChunks.putAll(exploredChunks);
		s.links.addAll(links);
		s.flags.addAll(flags);
		s.military = military.orElseGet(MilitaryState::new);
		s.lastKingdomId = lastKingdomId;
		s.lastVillageId = lastVillageId;
		return s;
	}));

	public static final String OLD_WORLD =
		"This world is from an older version of Civilizations. Make a new world.";

	private static DataResult<CivWorldState> checkVersion(CivWorldState state) {
		if (state.schemaVersion < CivWorldState.SCHEMA_VERSION) {
			return DataResult.error(() -> OLD_WORLD);
		}
		if (state.schemaVersion > CivWorldState.SCHEMA_VERSION) {
			return DataResult.error(() -> "Save was written by a newer version: schema " + state.schemaVersion);
		}
		return DataResult.success(state);
	}

	public static final Codec<CivWorldState> STATE = STATE_RECORD.flatXmap(StateCodecs::checkVersion,
		DataResult::success);

	public static final Codec<SimClock> CLOCK = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.optionalFieldOf("offset", 0L).forGetter(SimClock::offset),
		Codec.LONG.optionalFieldOf("lastWorld", 0L).forGetter(SimClock::lastWorld),
		Codec.BOOL.optionalFieldOf("started", false).forGetter(SimClock::started),
		Codec.BOOL.optionalFieldOf("paused", false).forGetter(SimClock::paused)
	).apply(i, SimClock::new));

	private StateCodecs() {
	}
}
