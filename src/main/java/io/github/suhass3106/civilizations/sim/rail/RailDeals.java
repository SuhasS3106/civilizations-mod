package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Time;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.kingdom.KingDeals;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.War;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Answer;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Party;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Passage;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Stage;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Ordered;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.OrderResult;
import io.github.suhass3106.civilizations.sim.rail.RailOrders.Refused;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPassengers;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

public final class RailDeals {
	public static final String PROPOSED = "deal_proposed";
	public static final String AGREED = "deal_agreed";
	public static final String REFUSED = "deal_refused";
	public static final String CHANGED = "deal_changed";
	public static final String CANNOT_PAY = "deal_cannot_pay";
	public static final String HOSTILE = "deal_hostile";
	public static final String CLOSED = "deal_closed";
	public static final String PASSAGE = "deal_passage";
	private static final int WHOLE = 100;

	private RailDeals() {
	}

	public static OrderResult propose(CivWorldState state, int ownVillage, int theirVillage, boolean soldiers) {
		Optional<Kingdom> own = Kingdoms.of(state, ownVillage);
		Optional<Kingdom> their = Kingdoms.of(state, theirVillage);
		if (own.isEmpty() || their.isEmpty() || own.get() == their.get()) {
			return new Refused("A deal needs a station of a different kingdom");
		}
		if (Wars.atWar(state, own.get().id, their.get().id)) {
			return new Refused("You are at war with this kingdom");
		}
		Optional<RailEdge> old = lineBetween(state, ownVillage, theirVillage);
		if (old.isPresent()) {
			return reopen(state, old.get(), own.get(), soldiers);
		}
		Optional<RailOrders.NodePair> nodes = RailOrders.closestNodes(state, ownVillage, theirVillage);
		if (nodes.isEmpty()) {
			return new Refused("Both villages need a train station");
		}
		OrderResult laid = RailOrders.lay(state, ownVillage, nodes.get().from(), nodes.get().to());
		if (laid instanceof Ordered ordered) {
			RailDeal deal = new RailDeal(state.rail.newId(), ordered.edgeId());
			deal.parties.add(new Party(own.get().id, ownVillage, WHOLE - WHOLE / 2, 0, 0, own.get().playerRuled()));
			deal.parties.add(new Party(their.get().id, theirVillage, WHOLE / 2, 0, 0, false));
			deal.soldiers = soldiers;
			deal.proposedAt = state.lastTick;
			state.rail.deals.add(deal);
		}
		return laid;
	}

	public static Optional<RailEdge> lineBetween(CivWorldState state, int first, int second) {
		return state.rail.edges.stream().filter(edge -> {
			int from = state.rail.villageOf(edge.fromNode);
			int to = state.rail.villageOf(edge.toNode);
			return edge.kind == EdgeKind.MAIN && edge.closed && !edge.status.isDead()
				&& (from == first && to == second || from == second && to == first);
		}).findFirst();
	}

	private static OrderResult reopen(CivWorldState state, RailEdge edge, Kingdom proposer, boolean soldiers) {
		RailDeal old = state.rail.dealOn(edge.id).orElseThrow();
		if (old.stage != Stage.CLOSED || old.party(proposer.id).isEmpty()) {
			return new Refused("This line already has a proposal");
		}
		if (hasHostility(state, old)) {
			return new Refused("The partners are not friendly enough");
		}
		old.stage = Stage.PROPOSED;
		old.soldiers = soldiers;
		old.proposedAt = state.lastTick;
		old.parties.replaceAll(party -> party.withFee(0).withPaid(0).withAgreed(party.kingdomId() == proposer.id));
		old.passages.clear();
		old.soldierVotes.clear();
		tellOthers(state, old, proposer.id, PROPOSED);
		return new Ordered(edge.id);
	}

	public static void routed(CivWorldState state, int edgeId, Set<Integer> crossed) {
		state.rail.dealOn(edgeId).filter(deal -> deal.stage == Stage.PROPOSED).ifPresent(deal -> {
			for (int kingdomId : new TreeSet<>(crossed)) {
				Kingdoms.byId(state, kingdomId).filter(kingdom -> deal.party(kingdom.id).isEmpty())
					.ifPresent(kingdom -> deal.parties.add(new Party(kingdom.id, kingdom.capitalId, 0, 0, 0, false)));
			}
			deal.proposedAt = state.lastTick;
			tellOthers(state, deal, deal.parties.getFirst().kingdomId(), PROPOSED);
		});
	}

	public static boolean isReopening(RailEdge edge) {
		return edge.closed;
	}

	public static boolean isAnswerable(CivWorldState state, RailDeal deal) {
		return deal.stage == Stage.PROPOSED && state.rail.edge(deal.edgeId)
			.filter(edge -> isReopening(edge) || edge.status == EdgeStatus.QUOTED).isPresent();
	}

	public static long price(CivWorldState state, RailDeal deal) {
		return state.rail.edge(deal.edgeId).filter(edge -> !isReopening(edge))
			.flatMap(edge -> edge.quote(deal.tracks, BridgeOffer.AS_WIDE_AS_THE_TRACKS, state.lastTick))
			.map(LineQuote::total).orElse(0L);
	}

	public static long total(CivWorldState state, RailDeal deal) {
		return price(state, deal) + deal.parties.stream().mapToLong(Party::fee).sum();
	}

	public static long due(CivWorldState state, RailDeal deal, int kingdomId) {
		long total = total(state, deal);
		long others = deal.parties.stream().skip(1).mapToLong(party -> total * party.share() / WHOLE).sum();
		return deal.parties.getFirst().kingdomId() == kingdomId ? total - others
			: deal.party(kingdomId).map(party -> total * party.share() / WHOLE).orElse(0L);
	}

	public static Optional<Village> payer(CivWorldState state, Party party) {
		int village = Kingdoms.of(state, party.villageId()).filter(owner -> owner.id == party.kingdomId()).isPresent()
			? party.villageId()
			: Kingdoms.byId(state, party.kingdomId()).map(kingdom -> kingdom.capitalId).orElse(RailEdge.NONE);
		return Villages.byId(state, village);
	}

	public static Optional<String> accept(CivWorldState state, int dealId, int kingdomId, RailSettings settings) {
		Optional<RailDeal> found = state.rail.deal(dealId).filter(deal -> isAnswerable(state, deal))
			.filter(deal -> deal.party(kingdomId).filter(party -> !party.agreed()).isPresent());
		if (found.isEmpty()) {
			return Optional.of("There is no proposal for you to accept");
		}
		RailDeal deal = found.get();
		deal.replace(deal.party(kingdomId).orElseThrow().withAgreed(true));
		return deal.parties.stream().allMatch(Party::agreed) ? start(state, deal, settings) : Optional.empty();
	}

	private static Optional<String> start(CivWorldState state, RailDeal deal, RailSettings settings) {
		for (Party party : List.copyOf(deal.parties)) {
			CoinsCost share = new CoinsCost(due(state, deal, party.kingdomId()));
			if (payer(state, party).filter(share::canPay).isEmpty()) {
				deal.replace(party.withAgreed(false));
				tellAll(state, deal, CANNOT_PAY);
				return Optional.of("A partner cannot pay its share of " + share.amount() + " crowns");
			}
		}
		RailEdge edge = state.rail.edge(deal.edgeId).orElseThrow();
		Optional<LineQuote> quote = isReopening(edge) ? Optional.empty()
			: edge.quote(deal.tracks, BridgeOffer.AS_WIDE_AS_THE_TRACKS, state.lastTick);
		List<Long> shares = deal.parties.stream().map(party -> due(state, deal, party.kingdomId())).toList();
		for (int i = 0; i < shares.size(); i++) {
			Party party = deal.parties.get(i);
			new CoinsCost(shares.get(i)).pay(payer(state, party).orElseThrow());
			deal.parties.set(i, party.withPaid(shares.get(i)));
		}
		deal.stage = Stage.RUNNING;
		deal.hostileSince = RailDeal.NEVER;
		deal.ends().forEach(party -> deal.openStations.add(party.villageId()));
		edge.closed = false;
		quote.ifPresent(order -> RailOrders.begin(state, edge, order, settings));
		tellAll(state, deal, AGREED);
		return Optional.empty();
	}

	public static void refuse(CivWorldState state, int dealId, int kingdomId) {
		state.rail.deal(dealId).filter(deal -> deal.stage == Stage.PROPOSED && deal.party(kingdomId).isPresent())
			.ifPresent(deal -> {
				tellOthers(state, deal, kingdomId, REFUSED);
				drop(state, deal);
			});
	}

	private static void drop(CivWorldState state, RailDeal deal) {
		RailEdge edge = state.rail.edge(deal.edgeId).orElseThrow();
		if (isReopening(edge)) {
			deal.stage = Stage.CLOSED;
			deal.parties.replaceAll(party -> party.withAgreed(false));
			return;
		}
		edge.cost = 0;
		RailOrders.close(state, edge);
		state.rail.deals.remove(deal);
	}

	public static Optional<String> setShare(CivWorldState state, int dealId, int author, int target, int percent) {
		return change(state, dealId, author, deal -> split(deal, target, percent));
	}

	public static Optional<RailDeal> affordableOffer(CivWorldState state, RailDeal deal, Party party, long available) {
		RailDeal offer = deal.copy();
		for (int percent = party.share(); percent >= 0; percent--) {
			if (split(offer, party.kingdomId(), percent) && due(state, offer, party.kingdomId()) <= available) {
				return Optional.of(offer);
			}
		}
		return Optional.empty();
	}

	private static boolean split(RailDeal deal, int target, int percent) {
		Optional<Party> changed = deal.party(target);
		Optional<Party> other = deal.ends().stream().filter(party -> party.kingdomId() != target).findFirst();
		if (changed.isEmpty() || other.isEmpty() || percent < 0 || percent > WHOLE) {
			return false;
		}
		int rest = WHOLE - percent - deal.parties.stream()
			.filter(party -> party.kingdomId() != target && party.kingdomId() != other.get().kingdomId())
			.mapToInt(Party::share).sum();
		if (rest < 0) {
			return false;
		}
		deal.replace(changed.get().withShare(percent));
		deal.replace(other.get().withShare(rest));
		return true;
	}

	public static Optional<String> setTracks(CivWorldState state, int dealId, int author, int tracks) {
		return change(state, dealId, author, deal -> {
			boolean isOffered = state.rail.edge(deal.edgeId).flatMap(edge ->
				edge.quote(tracks, BridgeOffer.AS_WIDE_AS_THE_TRACKS, state.lastTick)).isPresent();
			deal.tracks = isOffered ? tracks : deal.tracks;
			return isOffered;
		});
	}

	public static Optional<String> askFee(CivWorldState state, int dealId, int author, long coins) {
		return change(state, dealId, author, deal -> {
			boolean isCrossed = deal.ends().stream().noneMatch(party -> party.kingdomId() == author) && coins >= 0;
			if (isCrossed) {
				deal.replace(deal.party(author).orElseThrow().withFee(coins));
			}
			return isCrossed;
		});
	}

	private static Optional<String> change(CivWorldState state, int dealId, int author,
			Predicate<RailDeal> edit) {
		Optional<RailDeal> found = state.rail.deal(dealId)
			.filter(deal -> isAnswerable(state, deal) && deal.party(author).isPresent());
		if (found.isEmpty() || !edit.test(found.get())) {
			return Optional.of("You cannot change this proposal in this way");
		}
		changedBy(state, found.get(), author);
		return Optional.empty();
	}

	private static void changedBy(CivWorldState state, RailDeal deal, int author) {
		deal.parties.replaceAll(party -> party.withAgreed(party.kingdomId() == author));
		deal.proposedAt = state.lastTick;
		tellOthers(state, deal, author, CHANGED);
	}

	public static Optional<String> setSoldiers(CivWorldState state, int dealId, int author, boolean allowed) {
		Optional<RailDeal> found = state.rail.deal(dealId).filter(deal -> deal.party(author).isPresent());
		if (found.filter(deal -> deal.stage == Stage.RUNNING).isPresent()) {
			RailDeal deal = found.get();
			if (allowed == deal.soldiers) {
				deal.soldierVotes.remove(author);
				return Optional.empty();
			}
			deal.soldierVotes.add(author);
			if (deal.parties.stream().allMatch(party -> deal.soldierVotes.contains(party.kingdomId())
					|| isComputerAndAgrees(state, deal, party, allowed))) {
				deal.soldiers = allowed;
				deal.soldierVotes.clear();
				tellAll(state, deal, CHANGED);
			} else {
				tellOthers(state, deal, author, CHANGED);
			}
			return Optional.empty();
		}
		return change(state, dealId, author, deal -> {
			deal.soldiers = allowed;
			return true;
		});
	}

	private static boolean isComputerAndAgrees(CivWorldState state, RailDeal deal, Party party, boolean allowed) {
		return Kingdoms.byId(state, party.kingdomId())
			.filter(kingdom -> !kingdom.playerRuled() && KingDeals.vote(state, deal, kingdom, allowed).agrees())
			.isPresent();
	}

	public static OrderResult setStation(CivWorldState state, int dealId, int author, int villageId) {
		Optional<RailDeal> found = state.rail.deal(dealId).filter(deal -> isAnswerable(state, deal)
			&& deal.ends().stream().anyMatch(party -> party.kingdomId() == author));
		if (found.isEmpty() || state.rail.edge(found.get().edgeId).filter(RailDeals::isReopening).isPresent()) {
			return new Refused("You cannot change the station of this proposal");
		}
		RailDeal deal = found.get();
		Party first = deal.parties.getFirst();
		Party second = deal.parties.get(1);
		int from = first.kingdomId() == author ? villageId : first.villageId();
		int to = second.kingdomId() == author ? villageId : second.villageId();
		boolean isOwn = Kingdoms.of(state, villageId).filter(owner -> owner.id == author).isPresent();
		if (!isOwn || RailOrders.stationNodes(state, villageId).isEmpty()) {
			return new Refused("Select a station of your own kingdom");
		}
		drop(state, deal);
		OrderResult result = propose(state, from, to, deal.soldiers);
		if (result instanceof Ordered ordered) {
			RailDeal next = state.rail.dealOn(ordered.edgeId()).orElseThrow();
			next.replace(next.parties.getFirst().withShare(first.share()));
			next.replace(next.parties.get(1).withShare(second.share()));
			next.parties.replaceAll(party -> party.withAgreed(party.kingdomId() == author));
		}
		return result;
	}

	public static boolean setOpen(CivWorldState state, int dealId, int kingdomId, int villageId, boolean open) {
		boolean isOwn = Kingdoms.of(state, villageId).filter(owner -> owner.id == kingdomId).isPresent()
			&& !RailOrders.stationNodes(state, villageId).isEmpty();
		Optional<RailDeal> found = state.rail.deal(dealId)
			.filter(deal -> isOwn && deal.party(kingdomId).isPresent());
		found.ifPresent(deal -> {
			if (open) {
				deal.openStations.add(villageId);
			} else {
				deal.openStations.remove(villageId);
				state.rail.trains.stream().filter(train -> train.troops.isEmpty())
					.filter(train -> !mayStop(state, train.villageId, villageId))
					.forEach(train -> dropStop(train, villageId));
			}
		});
		return found.isPresent();
	}

	private static void dropStop(TrainState train, int villageId) {
		if (!train.service.stops().contains(villageId)) {
			return;
		}
		List<Integer> left = train.service.stops().stream().filter(stop -> stop != villageId).toList();
		List<Integer> stops = left.isEmpty() ? List.of(train.villageId) : left;
		train.service = new Service(stops, train.service.next() % stops.size());
	}

	public static boolean mayStop(CivWorldState state, int trainVillage, int stop) {
		return trainVillage == stop || Kingdoms.of(state, trainVillage).filter(own -> own.villageIds.contains(stop)
			|| state.rail.deals.stream().anyMatch(deal -> deal.stage == Stage.RUNNING && deal.party(own.id).isPresent()
				&& deal.openStations.contains(stop))).isPresent();
	}

	public static boolean isPartnerLine(CivWorldState state, RailEdge edge, int villageId) {
		return Kingdoms.of(state, villageId).filter(own -> state.rail.dealOn(edge.id)
			.filter(deal -> deal.stage != Stage.PROPOSED && deal.party(own.id).isPresent()).isPresent()).isPresent();
	}

	public static boolean carriesSoldiers(CivWorldState state, RailEdge edge, int guestId) {
		Optional<RailDeal> found = state.rail.dealOn(edge.id)
			.filter(deal -> deal.stage == Stage.RUNNING && deal.soldiers && deal.party(guestId).isPresent());
		if (found.isEmpty()) {
			return false;
		}
		RailDeal deal = found.get();
		List<War> wars = state.military.wars.stream()
			.filter(war -> war.attackers.contains(guestId) || war.defenders.contains(guestId)).toList();
		List<Answer> answers = new ArrayList<>();
		for (War war : wars) {
			for (Party host : deal.ends()) {
				if (host.kingdomId() != guestId) {
					answers.add(passage(state, deal, war.id, guestId, host.kingdomId()));
				}
			}
		}
		return answers.stream().allMatch(answer -> answer == Answer.ALLOWED);
	}

	private static Answer passage(CivWorldState state, RailDeal deal, int warId, int guestId, int hostId) {
		Optional<Passage> known = deal.passages.stream()
			.filter(asked -> asked.warId() == warId && asked.guestId() == guestId && asked.hostId() == hostId).findFirst();
		if (known.isPresent()) {
			return known.get().answer();
		}
		Optional<Kingdom> host = Kingdoms.byId(state, hostId);
		deal.passages.add(new Passage(warId, guestId, hostId, Answer.ASKED));
		host.ifPresent(kingdom -> {
			if (kingdom.playerRuled()) {
				Members.tell(state, kingdom, state.lastTick, PASSAGE, List.of(lineName(state, deal)));
			} else {
				var order = KingDeals.passage(kingdom, guestId, warId);
				answerPassage(state, deal.id, hostId, order.warId(), order.allowed());
			}
		});
		return deal.passages.getLast().answer();
	}

	public static boolean answerPassage(CivWorldState state, int dealId, int hostId, int warId, boolean allowed) {
		Optional<RailDeal> found = state.rail.deal(dealId);
		found.ifPresent(deal -> deal.passages.replaceAll(asked -> asked.warId() == warId && asked.hostId() == hostId
			? new Passage(warId, asked.guestId(), hostId, allowed ? Answer.ALLOWED : Answer.REFUSED) : asked));
		return found.isPresent();
	}

	public static boolean gavePassageAgainst(CivWorldState state, int kingId, int hostId) {
		return state.rail.deals.stream().flatMap(deal -> deal.passages.stream())
			.filter(given -> given.hostId() == hostId && given.answer() == Answer.ALLOWED)
			.anyMatch(given -> state.military.wars.stream()
				.anyMatch(war -> war.id == given.warId() && war.opposes(kingId, given.guestId())));
	}

	public static long cancel(CivWorldState state, RailEdge edge) {
		Optional<RailDeal> found = state.rail.dealOn(edge.id);
		if (found.isEmpty()) {
			return 0;
		}
		RailDeal deal = found.get();
		if (deal.stage == Stage.PROPOSED) {
			tellAll(state, deal, REFUSED);
			drop(state, deal);
			return 0;
		}
		return isUnfinished(edge) ? endEarly(state, deal, edge) : 0;
	}

	public static boolean isUnfinished(RailEdge edge) {
		return edge.status.isLaid() && (edge.status != EdgeStatus.ACTIVE || edge.laying > 0)
			|| edge.ordered.isPresent();
	}

	private static long endEarly(CivWorldState state, RailDeal deal, RailEdge edge) {
		long paid = deal.parties.stream().mapToLong(Party::paid).sum();
		double length = edge.lengthToBuild();
		long used = length <= 0 ? 0 : (long) Math.ceil(edge.cost * Math.min(1, edge.builtDistance / length));
		long unused = Math.max(0, paid - used);
		List<Long> refunds = new ArrayList<>(deal.parties.stream()
			.map(party -> paid == 0 ? 0L : unused * party.paid() / paid).toList());
		long left = unused - refunds.stream().mapToLong(Long::longValue).sum();
		for (int i = 0; i < refunds.size() && left > 0; i++) {
			if (deal.parties.get(i).paid() > 0) {
				refunds.set(i, refunds.get(i) + 1);
				left--;
			}
		}
		for (int i = 0; i < refunds.size(); i++) {
			CoinsCost refund = new CoinsCost(refunds.get(i));
			payer(state, deal.parties.get(i)).ifPresent(refund::giveBack);
		}
		edge.cost = 0;
		edge.ordered = Optional.empty();
		RailOrders.close(state, edge);
		state.rail.deals.remove(deal);
		return unused;
	}

	public static void step(CivWorldState state, RailSettings settings, long tick) {
		TrainPassengers.sendStrandedHome(state);
		for (RailDeal deal : List.copyOf(state.rail.deals)) {
			Optional<RailEdge> edge = state.rail.edge(deal.edgeId);
			if (edge.isEmpty()) {
				state.rail.deals.remove(deal);
				continue;
			}
			switch (deal.stage) {
				case PROPOSED -> answerOrExpire(state, deal, settings, tick);
				case RUNNING -> run(state, deal, edge.get(), settings, tick);
				case CLOSED -> forgetWhenOneKingdom(state, deal, edge.get());
			}
		}
	}

	private static void answerOrExpire(CivWorldState state, RailDeal deal, RailSettings settings, long tick) {
		if (tick - deal.proposedAt >= settings.deals().proposalDays() * Time.DAY || hasLostItsStation(state, deal)) {
			tellAll(state, deal, REFUSED);
			drop(state, deal);
		} else if (isAnswerable(state, deal)) {
			KingDeals.answer(state, deal, settings);
		}
	}

	private static void run(CivWorldState state, RailDeal deal, RailEdge edge, RailSettings settings, long tick) {
		if (!isUnfinished(edge)) {
			payTheFees(state, deal);
		}
		if (!handOver(state, deal, edge)) {
			return;
		}
		if (hasWar(state, deal)) {
			close(state, deal, edge);
		} else if (!hasHostility(state, deal)) {
			deal.hostileSince = RailDeal.NEVER;
		} else if (deal.hostileSince == RailDeal.NEVER) {
			deal.hostileSince = tick;
			tellAll(state, deal, HOSTILE);
		} else if (tick - deal.hostileSince >= settings.deals().hostileDays() * Time.DAY) {
			close(state, deal, edge);
		}
	}

	private static void payTheFees(CivWorldState state, RailDeal deal) {
		if (deal.parties.stream().noneMatch(party -> party.paid() > 0)) {
			return;
		}
		for (Party party : deal.parties) {
			CoinsCost fee = new CoinsCost(party.fee());
			payer(state, party).ifPresent(fee::giveBack);
		}
		deal.parties.replaceAll(party -> party.withFee(0).withPaid(0));
	}

	private static boolean handOver(CivWorldState state, RailDeal deal, RailEdge edge) {
		deal.parties.removeIf(party -> deal.ends().stream().noneMatch(end -> end == party)
			&& Kingdoms.byId(state, party.kingdomId()).isEmpty());
		for (Party party : List.copyOf(deal.ends())) {
			Optional<Kingdom> owner = Kingdoms.of(state, party.villageId());
			if (owner.filter(kingdom -> kingdom.id == party.kingdomId()).isPresent()) {
				continue;
			}
			if (deal.ends().stream().anyMatch(end -> end != party
					&& owner.filter(kingdom -> kingdom.id == end.kingdomId()).isPresent())) {
				state.rail.deals.remove(deal);
				return false;
			}
			if (owner.isEmpty() || deal.parties.stream().filter(other -> other != party)
					.anyMatch(other -> isEnemy(state, owner.get().id, other.kingdomId()))) {
				close(state, deal, edge);
				return false;
			}
			deal.replaceHolder(party, owner.get().id);
			mergeTheThirdPlace(deal, owner.get().id);
		}
		return true;
	}

	private static void mergeTheThirdPlace(RailDeal deal, int kingdomId) {
		List<Party> places = deal.parties.stream().filter(party -> party.kingdomId() == kingdomId).toList();
		if (places.size() > 1) {
			Party end = places.getFirst();
			Party third = places.getLast();
			deal.parties.remove(third);
			deal.replace(end.withShare(end.share() + third.share()).withPaid(end.paid() + third.paid()));
		}
	}

	private static boolean hasLostItsStation(CivWorldState state, RailDeal deal) {
		return deal.ends().stream().anyMatch(party -> Kingdoms.of(state, party.villageId())
			.filter(owner -> owner.id == party.kingdomId()).isEmpty());
	}

	private static boolean isEnemy(CivWorldState state, int first, int second) {
		return Wars.atWar(state, first, second) || areHostile(state, first, second);
	}

	private static boolean areHostile(CivWorldState state, int first, int second) {
		Optional<Kingdom> one = Kingdoms.byId(state, first);
		Optional<Kingdom> other = Kingdoms.byId(state, second);
		return one.isPresent() && other.isPresent() && Relations.state(one.get(), other.get()) == RelationState.HOSTILE;
	}

	public static boolean hasWar(CivWorldState state, RailDeal deal) {
		return deal.parties.stream().anyMatch(party -> deal.parties.stream()
			.anyMatch(other -> Wars.atWar(state, party.kingdomId(), other.kingdomId())));
	}

	public static boolean hasHostility(CivWorldState state, RailDeal deal) {
		return deal.parties.stream().anyMatch(party -> deal.parties.stream()
			.anyMatch(other -> areHostile(state, party.kingdomId(), other.kingdomId())));
	}

	private static void close(CivWorldState state, RailDeal deal, RailEdge edge) {
		tellAll(state, deal, CLOSED);
		if (isUnfinished(edge)) {
			endEarly(state, deal, edge);
			return;
		}
		deal.stage = Stage.CLOSED;
		deal.parties.replaceAll(party -> party.withAgreed(false));
		edge.closed = true;
	}

	private static void forgetWhenOneKingdom(CivWorldState state, RailDeal deal, RailEdge edge) {
		Optional<Kingdom> from = Kingdoms.of(state, state.rail.villageOf(edge.fromNode));
		if (from.isPresent() && from.equals(Kingdoms.of(state, state.rail.villageOf(edge.toNode)))) {
			edge.closed = false;
			state.rail.deals.remove(deal);
		}
	}

	private static String lineName(CivWorldState state, RailDeal deal) {
		return state.rail.edge(deal.edgeId).map(edge -> RailOrders.lineName(state, edge)).orElse("?");
	}

	private static void tellAll(CivWorldState state, RailDeal deal, String event) {
		tellOthers(state, deal, RailEdge.NONE, event);
	}

	private static void tellOthers(CivWorldState state, RailDeal deal, int author, String event) {
		List<String> line = List.of(lineName(state, deal));
		deal.parties.stream().filter(party -> party.kingdomId() != author)
			.flatMap(party -> Kingdoms.byId(state, party.kingdomId()).stream())
			.forEach(kingdom -> Members.tell(state, kingdom, state.lastTick, event, line));
	}
}
