package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.DistrictKey;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

public final class Village {
	public static final int CHRONICLE_SIZE = 20;
	public static final int LEDGER_DAYS = 7;

	public final int id;
	public String name;
	public Pos centre;
	public int buildRadius;
	public Approval approval = new Approval();
	public Treasury treasury = new Treasury();
	public double taxRate = 1.0;
	public long food;
	public Stockpile stockpile = new Stockpile(SimConfig.defaults().stockpileBaseCapacity());
	public VillageKind kind = VillageKind.SETTLEMENT;
	public Integer parentId;
	public String districtKey;
	public ResourceLands.Resource resource;
	public long energy;
	public StationTowns.Stage stage = StationTowns.Stage.OUTPOST;
	public int goodsMovedThisWeek;
	public int idleDays;
	public int growthPoints;
	public final List<Citizen> citizens = new ArrayList<>();
	public final EnumMap<Job, Integer> jobTargets = new EnumMap<>(Job.class);
	public final List<Building> buildings = new ArrayList<>();
	public final List<ConstructionJob> constructionQueue = new ArrayList<>();
	public final List<WorkItem> backlog = new ArrayList<>();
	public final Set<Pos> scaffolding = new LinkedHashSet<>();
	public final Map<Integer, Effects> buildingEffects = new TreeMap<>();
	public final Deque<String> chronicle = new ArrayDeque<>();
	public final Deque<DayAccount> ledger = new ArrayDeque<>();
	public final long seed;
	public int nextId = 1;
	public boolean autoGrowth;
	public Need need;
	public String wantedBuilding = "";
	public double factoryShare = 1;
	public Integer growthJobId;
	public String siteKey;
	public final List<String> guaranteedProfessions = new ArrayList<>();
	public final Map<String, Long> missingSince = new TreeMap<>();
	public final Map<String, Long> noPlaceSince = new TreeMap<>();
	public final List<Long> golemDeathDays = new ArrayList<>();
	public final Map<UUID, Pos> golems = new TreeMap<>();
	public final Set<Integer> poweredBuildings = new TreeSet<>();
	public final Set<Integer> workedBuildings = new TreeSet<>();
	public final Set<Pos> paths = new LinkedHashSet<>();
	public final Set<Integer> unstocked = new TreeSet<>();
	public boolean walled;

	public Village(int id, String name, Pos centre, long seed) {
		this.id = id;
		this.name = name;
		this.centre = centre;
		this.seed = seed;
	}

	public void recordDay(DayAccount account) {
		ledger.addLast(account);
		while (ledger.size() > LEDGER_DAYS) {
			ledger.removeFirst();
		}
	}

	public Optional<String> landKey() {
		if (siteKey != null) {
			return Optional.of(siteKey);
		}
		return kind.has(VillageKind.Trait.SPREADS_LAND) ? Optional.of(DistrictKey.planted(id)) : Optional.empty();
	}

	public double distanceTo(Vec3d place) {
		return Vec3d.horizontalDistance(centre.x(), centre.z(), place.x(), place.z());
	}

	public Optional<Building> building(int id) {
		return buildings.stream().filter(building -> building.id() == id).findFirst();
	}

	public boolean hasBuilding(String definitionId) {
		return buildings.stream().anyMatch(building -> building.definitionId().equals(definitionId));
	}

	public long livingCitizens() {
		return citizens.stream().filter(citizen -> !citizen.dead).count();
	}

	public int newId() {
		return nextId++;
	}

	public void log(String entry) {
		chronicle.addLast(entry);
		while (chronicle.size() > CHRONICLE_SIZE) {
			chronicle.removeFirst();
		}
	}

	public boolean logOnce(String entry) {
		if (chronicle.contains(entry)) {
			return false;
		}
		log(entry);
		return true;
	}

	public Village copy() {
		Village v = new Village(id, name, centre, seed);
		v.buildRadius = buildRadius;
		v.approval = approval.copy();
		v.treasury = treasury.copy();
		v.taxRate = taxRate;
		v.food = food;
		v.stockpile = stockpile.copy();
		citizens.forEach(c -> v.citizens.add(c.copy()));
		v.jobTargets.putAll(jobTargets);
		v.buildings.addAll(buildings);
		constructionQueue.forEach(j -> v.constructionQueue.add(j.copy()));
		v.backlog.addAll(backlog);
		v.scaffolding.addAll(scaffolding);
		v.buildingEffects.putAll(buildingEffects);
		v.chronicle.addAll(chronicle);
		v.ledger.addAll(ledger);
		v.nextId = nextId;
		v.autoGrowth = autoGrowth;
		v.need = need;
		v.wantedBuilding = wantedBuilding;
		v.factoryShare = factoryShare;
		v.growthJobId = growthJobId;
		v.siteKey = siteKey;
		v.kind = kind;
		v.parentId = parentId;
		v.districtKey = districtKey;
		v.resource = resource;
		v.energy = energy;
		v.stage = stage;
		v.goodsMovedThisWeek = goodsMovedThisWeek;
		v.idleDays = idleDays;
		v.growthPoints = growthPoints;
		v.guaranteedProfessions.addAll(guaranteedProfessions);
		v.missingSince.putAll(missingSince);
		v.noPlaceSince.putAll(noPlaceSince);
		v.golemDeathDays.addAll(golemDeathDays);
		v.golems.putAll(golems);
		v.poweredBuildings.addAll(poweredBuildings);
		v.workedBuildings.addAll(workedBuildings);
		v.paths.addAll(paths);
		v.unstocked.addAll(unstocked);
		v.walled = walled;
		return v;
	}

	public boolean sameContent(Village v) {
		return id == v.id
			&& name.equals(v.name)
			&& Objects.equals(centre, v.centre)
			&& buildRadius == v.buildRadius
			&& approval.equals(v.approval)
			&& treasury.equals(v.treasury)
			&& taxRate == v.taxRate
			&& food == v.food
			&& stockpile.equals(v.stockpile)
			&& citizens.equals(v.citizens)
			&& jobTargets.equals(v.jobTargets)
			&& buildings.equals(v.buildings)
			&& constructionQueue.equals(v.constructionQueue)
			&& backlog.equals(v.backlog)
			&& scaffolding.equals(v.scaffolding)
			&& buildingEffects.equals(v.buildingEffects)
			&& List.copyOf(chronicle).equals(List.copyOf(v.chronicle))
			&& List.copyOf(ledger).equals(List.copyOf(v.ledger))
			&& seed == v.seed
			&& nextId == v.nextId
			&& autoGrowth == v.autoGrowth
			&& need == v.need
			&& wantedBuilding.equals(v.wantedBuilding)
			&& factoryShare == v.factoryShare
			&& Objects.equals(growthJobId, v.growthJobId)
			&& Objects.equals(siteKey, v.siteKey)
			&& kind == v.kind
			&& Objects.equals(parentId, v.parentId)
			&& Objects.equals(districtKey, v.districtKey)
			&& resource == v.resource
			&& energy == v.energy
			&& stage == v.stage
			&& goodsMovedThisWeek == v.goodsMovedThisWeek
			&& idleDays == v.idleDays
			&& growthPoints == v.growthPoints
			&& guaranteedProfessions.equals(v.guaranteedProfessions)
			&& missingSince.equals(v.missingSince)
			&& noPlaceSince.equals(v.noPlaceSince)
			&& golemDeathDays.equals(v.golemDeathDays)
			&& golems.equals(v.golems)
			&& poweredBuildings.equals(v.poweredBuildings)
			&& workedBuildings.equals(v.workedBuildings)
			&& paths.equals(v.paths)
			&& unstocked.equals(v.unstocked)
			&& walled == v.walled;
	}
}
