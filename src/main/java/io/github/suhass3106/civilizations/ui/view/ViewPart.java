package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.ApprovalBreakdown;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Mood;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.JobStage;
import io.github.suhass3106.civilizations.sim.growth.Need;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns.Stage;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.tactic.Appeal;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.sim.research.Missing;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public sealed interface ViewPart {
	record SettlementRow(int villageId, String name, boolean capital) {
	}

	record Header(
		int villageId,
		String villageName,
		int kingdomId,
		String kingdomName,
		int kingdomColour,
		Banner kingdomBanner,
		List<SettlementRow> settlements,
		String era,
		long coins,
		double approval,
		long food,
		long foodDelta,
		int living,
		int beds,
		int radius,
		Optional<JobStage> stage,
		List<String> chronicle,
		ComplexSize complex
	) implements ViewPart {
	}

	enum ComplexSize {
		NO_COMPLEX,
		SMALL,
		LARGE
	}

	record CitizenRow(int id, String name, Job job, Optional<Job> override, boolean child, boolean striking,
			Mood mood, Optional<Integer> home, boolean canTrade) {
	}

	record CitizensPart(Map<Job, Integer> targets, List<CitizenRow> rows) implements ViewPart {
	}

	record RequirementRow(String building, int min, int have) {
		public static final String TOPIC = "topic:";

		public Optional<String> topic() {
			return building.startsWith(TOPIC) ? Optional.of(building.substring(TOPIC.length())) : Optional.empty();
		}
	}

	record CostRow(String good, long amount, long have) {
	}

	record CatalogueEntry(String id, String category, List<CostRow> cost, List<RequirementRow> requirements,
			boolean affordable, Effects effects) {
	}

	record JobRow(int id, String type, String definitionId, int level, JobStage stage, int next, int total) {
	}

	record NextLevel(List<CostRow> cost, List<RequirementRow> requirements, boolean affordable, int staff) {
	}

	record BuildingRow(int id, String definitionId, int level, boolean busy, int staffWorking, int staffRequired,
			Optional<NextLevel> next, boolean upgradable, Optional<Power.Problem> problem) {
	}

	record GrowthRow(boolean on, Optional<Need> need, Optional<Integer> jobId, long reserve) {
	}

	record BuildPart(List<CatalogueEntry> catalogue, List<JobRow> jobs, List<BuildingRow> buildings, GrowthRow growth)
			implements ViewPart {
	}

	record TreasuryPart(
		long balance,
		double taxRate,
		DayAccount forecast,
		List<DayAccount> ledger,
		Map<String, Long> stockpile,
		long capacity,
		long emeraldRate,
		boolean seatIsBell
	) implements ViewPart {
	}

	record ApprovalPart(double value, ApprovalBreakdown breakdown, double strikeThreshold,
			double emigrationThreshold) implements ViewPart {
	}

	record Outline(int id, String definitionId, int minX, int minZ, int maxX, int maxZ, boolean site) {
	}

	record Marker(int x, int z, Job job) {
	}

	record MarkersPart(Pos centre, int radius, List<Outline> buildings, List<Marker> citizens)
			implements ViewPart {
	}

	record TrainRow(int trainId, TrainPhase phase, long food, Map<String, Long> cargo, int passengers,
			List<CarKind> cars, Map<String, Long> orders, List<StopRow> stops, List<StopRow> choices,
			Optional<String> noWayTo) {
	}

	record StopRow(int villageId, String name) {
	}

	record LineRow(int edgeId, String from, String to, EdgeStatus status, double builtDistance, double length,
			long cost, List<TrainRow> trains, int fromVillageId, int toVillageId, double longestTrain,
			boolean hasRoom, int tracks, int laying, boolean canGrow, List<QuoteRow> quotes,
			boolean waitsForTrains, boolean isABranch, int levelForOneMoreTrack) {
		public boolean isASiding() {
			return fromVillageId == toVillageId;
		}
	}

	record QuoteRow(LineQuote costs, long expiresInTicks) {
	}

	record StationRow(int villageId, String name, int x, int z) {
	}

	record RailTerms(long coinsPerBlock, int maxRouteLength, long wagonItems, int coachSeats) {
	}

	enum DealVerb {
		PROPOSE,
		ACCEPT,
		REFUSE,
		SHARE,
		TRACKS,
		FEE,
		SOLDIERS,
		STATION,
		OPEN,
		ALLOW_PASSAGE,
		REFUSE_PASSAGE
	}

	record Words(String key, List<String> words) {
	}

	record DealButton(Words label, DealVerb verb, int target, long value) {
	}

	record DealRow(int dealId, List<Words> info, List<DealButton> buttons, List<Pos> route) {
	}

	record LinesPart(List<LineRow> lines, List<StationRow> stations, RailTerms terms, List<TrainRow> withoutLine,
			List<StationRow> abroad, List<DealRow> deals) implements ViewPart {
		public LinesPart(List<LineRow> lines, List<StationRow> stations, RailTerms terms, List<TrainRow> withoutLine) {
			this(lines, stations, terms, withoutLine, List.of(), List.of());
		}

		public long trainCount() {
			return Stream.concat(withoutLine.stream(), lines.stream().flatMap(line -> line.trains().stream()))
				.mapToInt(TrainRow::trainId).distinct().count();
		}
	}

	record MapPart(int revision, int minX, int minZ, int size, byte[] colours) implements ViewPart {
		@Override
		public boolean equals(Object o) {
			return o instanceof MapPart m
				&& revision == m.revision
				&& minX == m.minX
				&& minZ == m.minZ
				&& size == m.size;
		}

		@Override
		public int hashCode() {
			return Arrays.hashCode(new int[] {revision, minX, minZ, size});
		}
	}

	record SightPart(int minChunkX, int minChunkZ, int size, byte[] seen) implements ViewPart {
		public static final int FADE_CHUNKS = 6;

		public static SightPart of(int minChunkX, int minChunkZ, int size, BitSet seen) {
			return new SightPart(minChunkX, minChunkZ, size, seen.toByteArray());
		}

		public boolean sees(int chunkX, int chunkZ) {
			int column = chunkX - minChunkX;
			int row = chunkZ - minChunkZ;
			if (column < 0 || column >= size || row < 0 || row >= size) {
				return false;
			}
			int bit = row * size + column;
			return bit >> 3 < seen.length && (seen[bit >> 3] >> (bit & 7) & 1) == 1;
		}

		public boolean seesBlock(int x, int z) {
			return sees(x >> 4, z >> 4);
		}

		@Override
		public boolean equals(Object o) {
			return o instanceof SightPart s
				&& minChunkX == s.minChunkX
				&& minChunkZ == s.minChunkZ
				&& size == s.size
				&& Arrays.equals(seen, s.seen);
		}

		@Override
		public int hashCode() {
			return 31 * Arrays.hashCode(new int[] {minChunkX, minChunkZ, size}) + Arrays.hashCode(seen);
		}
	}

	record HolderRow(Optional<Integer> kingdomId, String name, int colour) {
	}

	record PlaceRow(String name, int x, int z, String kind) {
	}

	record TerritoryPart(int minChunkX, int minChunkZ, int size, byte[] holderIndex, List<HolderRow> holders,
			List<PlaceRow> places) implements ViewPart {
		@Override
		public boolean equals(Object o) {
			return o instanceof TerritoryPart t
				&& minChunkX == t.minChunkX
				&& minChunkZ == t.minChunkZ
				&& size == t.size
				&& Arrays.equals(holderIndex, t.holderIndex)
				&& holders.equals(t.holders)
				&& places.equals(t.places);
		}

		@Override
		public int hashCode() {
			int result = Arrays.hashCode(new Object[] {minChunkX, minChunkZ, size, holders, places});
			return 31 * result + Arrays.hashCode(holderIndex);
		}
	}

	record KingdomRow(Integer id, String name, int colour, Banner banner, int reputation, Standing standing,
			int settlements, long fine) {
	}

	record OutpostRow(int villageId, String name, Resource resource, Stage stage, int workers, int workerSlots,
			long perDay, long stored, long capacity) {
	}

	record FlowRow(String good, long made, long used, long onTheWay) {
		public long net() {
			return made - used;
		}
	}

	record LinkRow(int from, int to, LinkKind kind, LinkState state, int length, Pos fromAt, Pos toAt,
			Telegraph.Wire wire) {
	}

	record LandRow(String key, Resource resource, int x, int z, int distance, boolean here,
			Optional<ClaimRefusal> refusal) {
		public boolean claimable() {
			return here && refusal.isEmpty();
		}
	}

	record ResourcesPart(Map<String, Long> goods, long capacity, long energy, List<FlowRow> flows,
			List<OutpostRow> outposts, List<LinkRow> links, List<LandRow> lands) implements ViewPart {
		public long amount(String good) {
			return goods.getOrDefault(good, 0L);
		}

		public long stored() {
			return goods.values().stream().mapToLong(Long::longValue).sum();
		}

		public FlowRow flow(String good) {
			return flows.stream().filter(f -> f.good().equals(good)).findFirst()
				.orElseGet(() -> new FlowRow(good, 0, 0, 0));
		}
	}

	record KingdomsPart(List<KingdomRow> rows) implements ViewPart {
	}

	record Rect(int minX, int minZ, int maxX, int maxZ) {
	}

	record SettlementShape(String name, String kingdom, int colour, boolean capital, int x, int z, List<Rect> streets,
			List<Outline> buildings) {
	}

	record RadarArea(int x, int z, int radius) {
	}

	record ContactRow(int x, int z, Domain domain) {
	}

	record RadarPart(List<RadarArea> areas, List<ContactRow> contacts) implements ViewPart {
	}

	record SettlementsPart(List<SettlementShape> rows, Rect reach) implements ViewPart {
	}

	enum TopicState {
		FINISHED, ACTIVE, QUEUED, OPEN, LOCKED
	}

	record TopicLink(String from, boolean finished) {
	}

	record TopicRow(String id, TopicState state, int branch, int row, int hours, List<TopicLink> links,
			List<CostRow> cost, List<Missing> missing, List<String> unlocks) {
		public static final int FULL_BAR = -1;

		public boolean fullBar() {
			return branch == FULL_BAR;
		}
	}

	record EraBand(String era, List<TopicRow> topics) {
	}

	record ActiveTopic(String id, int percent, long hoursLeft, boolean paused) {
	}

	record AllyTopic(int kingdomId, String kingdom, String topic) {
	}

	record ResearchPart(int knowledge, List<EraBand> bands, Optional<ActiveTopic> active, List<String> queue,
			List<AllyTopic> allies) implements ViewPart {
		public static final ResearchPart EMPTY =
			new ResearchPart(0, List.of(), Optional.empty(), List.of(), List.of());

		public Optional<TopicRow> topic(String id) {
			return bands.stream().flatMap(band -> band.topics().stream()).filter(row -> row.id().equals(id)).findFirst();
		}
	}

	record PlanRow(String strategyId, Appeal.Reason reason, int chancePercent) {
	}

	record ArmyPlansRow(int armyId, String armyName, List<PlanRow> plans) {
	}

	record ReportRow(long day, int winnerSide, int ownLosses, int enemyLosses, String enemy) {
	}

	record PlansPart(List<ArmyPlansRow> armies, List<ReportRow> reports) implements ViewPart {
		public static final PlansPart EMPTY = new PlansPart(List.of(), List.of());
	}

	record DamageRow(StructureId id, String name, int percent, List<CostRow> price, boolean repairing) {
		public List<CostRow> missing() {
			return price.stream().filter(cost -> cost.have() < cost.amount())
				.map(cost -> new CostRow(cost.good(), cost.amount() - cost.have(), cost.have())).toList();
		}
	}

	record DamagePart(List<DamageRow> rows, boolean siege) implements ViewPart {
		public static final DamagePart EMPTY = new DamagePart(List.of(), false);
	}

	enum PlaneState {
		READY,
		BELOW_DECK,
		FLIES,
		RETURNS,
		REPAIRS,
		NO_FUEL
	}

	record PlaneRow(int craftId, String typeId, PlaneState state, int fuelPercent, int ammunition) {
	}

	record BaseRow(String name, boolean ship, int places, List<PlaneRow> planes) {
	}

	record AirPart(List<BaseRow> bases) implements ViewPart {
		public static final AirPart EMPTY = new AirPart(List.of());
	}
}
