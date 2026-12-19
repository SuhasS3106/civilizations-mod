package io.github.suhass3106.civilizations.sim;

import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.growth.Need;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public final class Village {
	public static final int CHRONICLE_SIZE = 20;
	public static final int LEDGER_DAYS = 7;

	public final int id;
	public final String name;
	public Pos centre;
	public int buildRadius;
	public final Map<PlayerRef, Integer> reputation = new HashMap<>();
	public final Map<PlayerRef, Long> lastContact = new HashMap<>();
	public final Set<PlayerRef> heroes = new HashSet<>();
	public Approval approval = new Approval();
	public Treasury treasury = new Treasury();
	public double taxRate = 1.0;
	public long food;
	public Stockpile stockpile = new Stockpile(SimConfig.defaults().stockpileBaseCapacity());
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
	public Integer growthJobId;
	public String siteKey;
	public final List<String> guaranteedProfessions = new ArrayList<>();
	public final Map<String, Long> missingSince = new TreeMap<>();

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

	public int newId() {
		return nextId++;
	}

	public void log(String entry) {
		chronicle.addLast(entry);
		while (chronicle.size() > CHRONICLE_SIZE) {
			chronicle.removeFirst();
		}
	}

	public Village copy() {
		Village v = new Village(id, name, centre, seed);
		v.buildRadius = buildRadius;
		v.reputation.putAll(reputation);
		v.lastContact.putAll(lastContact);
		v.heroes.addAll(heroes);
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
		v.growthJobId = growthJobId;
		v.siteKey = siteKey;
		v.guaranteedProfessions.addAll(guaranteedProfessions);
		v.missingSince.putAll(missingSince);
		return v;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Village v
			&& id == v.id
			&& name.equals(v.name)
			&& Objects.equals(centre, v.centre)
			&& buildRadius == v.buildRadius
			&& reputation.equals(v.reputation)
			&& lastContact.equals(v.lastContact)
			&& heroes.equals(v.heroes)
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
			&& Objects.equals(growthJobId, v.growthJobId)
			&& Objects.equals(siteKey, v.siteKey)
			&& guaranteedProfessions.equals(v.guaranteedProfessions)
			&& missingSince.equals(v.missingSince);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, name, centre, citizens, buildings, seed, nextId, siteKey, guaranteedProfessions, missingSince);
	}
}
