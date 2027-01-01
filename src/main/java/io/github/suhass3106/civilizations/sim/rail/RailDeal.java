package io.github.suhass3106.civilizations.sim.rail;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

public final class RailDeal {
	public static final long NEVER = -1;

	public enum Stage {
		PROPOSED,
		RUNNING,
		CLOSED
	}

	public enum Answer {
		ASKED,
		ALLOWED,
		REFUSED
	}

	public record Party(int kingdomId, int villageId, int share, long fee, long paid, boolean agreed) {
		public Party withShare(int percent) {
			return new Party(kingdomId, villageId, percent, fee, paid, agreed);
		}

		public Party withFee(long asked) {
			return new Party(kingdomId, villageId, share, asked, paid, agreed);
		}

		public Party withPaid(long coins) {
			return new Party(kingdomId, villageId, share, fee, coins, agreed);
		}

		public Party withAgreed(boolean yes) {
			return new Party(kingdomId, villageId, share, fee, paid, yes);
		}

		public Party heldBy(int kingdom) {
			return new Party(kingdom, villageId, share, fee, paid, agreed);
		}
	}

	public record Passage(int warId, int guestId, int hostId, Answer answer) {
	}

	public final int id;
	public final int edgeId;
	public final List<Party> parties = new ArrayList<>();
	public Stage stage = Stage.PROPOSED;
	public int tracks = 1;
	public boolean soldiers;
	public long proposedAt;
	public long hostileSince = NEVER;
	public final Set<Integer> openStations = new TreeSet<>();
	public final Set<Integer> soldierVotes = new TreeSet<>();
	public final List<Passage> passages = new ArrayList<>();

	public RailDeal(int id, int edgeId) {
		this.id = id;
		this.edgeId = edgeId;
	}

	public Optional<Party> party(int kingdomId) {
		return parties.stream().filter(party -> party.kingdomId() == kingdomId).findFirst();
	}

	public void replace(Party changed) {
		parties.replaceAll(party -> party.kingdomId() == changed.kingdomId() ? changed : party);
	}

	public void replaceHolder(Party former, int kingdomId) {
		parties.replaceAll(party -> party.equals(former) ? former.heldBy(kingdomId) : party);
	}

	public List<Party> ends() {
		return parties.subList(0, Math.min(2, parties.size()));
	}

	public int largestPayer() {
		return parties.stream().max(Comparator.comparingInt(Party::share)).map(Party::kingdomId).orElse(RailEdge.NONE);
	}

	public RailDeal copy() {
		RailDeal deal = new RailDeal(id, edgeId);
		deal.parties.addAll(parties);
		deal.stage = stage;
		deal.tracks = tracks;
		deal.soldiers = soldiers;
		deal.proposedAt = proposedAt;
		deal.hostileSince = hostileSince;
		deal.openStations.addAll(openStations);
		deal.soldierVotes.addAll(soldierVotes);
		deal.passages.addAll(passages);
		return deal;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof RailDeal deal && id == deal.id && edgeId == deal.edgeId && parties.equals(deal.parties)
			&& stage == deal.stage && tracks == deal.tracks && soldiers == deal.soldiers && proposedAt == deal.proposedAt
			&& hostileSince == deal.hostileSince && openStations.equals(deal.openStations)
			&& soldierVotes.equals(deal.soldierVotes) && passages.equals(deal.passages);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, edgeId, parties, stage, tracks, soldiers, proposedAt, hostileSince, openStations,
			soldierVotes, passages);
	}
}
