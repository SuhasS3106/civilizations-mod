package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import java.util.List;

final class RailDealCodecs {
	private static final Codec<RailDeal.Party> PARTY = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(RailDeal.Party::kingdomId),
		Codec.INT.fieldOf("village").forGetter(RailDeal.Party::villageId),
		Codec.INT.fieldOf("share").forGetter(RailDeal.Party::share),
		Codec.LONG.optionalFieldOf("fee", 0L).forGetter(RailDeal.Party::fee),
		Codec.LONG.optionalFieldOf("paid", 0L).forGetter(RailDeal.Party::paid),
		Codec.BOOL.optionalFieldOf("agreed", false).forGetter(RailDeal.Party::agreed)
	).apply(i, RailDeal.Party::new));

	private static final Codec<RailDeal.Passage> PASSAGE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("war").forGetter(RailDeal.Passage::warId),
		Codec.INT.fieldOf("guest").forGetter(RailDeal.Passage::guestId),
		Codec.INT.fieldOf("host").forGetter(RailDeal.Passage::hostId),
		StateCodecs.enumCodec(RailDeal.Answer.class).fieldOf("answer").forGetter(RailDeal.Passage::answer)
	).apply(i, RailDeal.Passage::new));

	static final Codec<RailDeal> DEAL = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(deal -> deal.id),
		Codec.INT.fieldOf("line").forGetter(deal -> deal.edgeId),
		PARTY.listOf().fieldOf("parties").forGetter(deal -> deal.parties),
		StateCodecs.enumCodec(RailDeal.Stage.class).fieldOf("stage").forGetter(deal -> deal.stage),
		Codec.INT.optionalFieldOf("tracks", 1).forGetter(deal -> deal.tracks),
		Codec.BOOL.optionalFieldOf("soldiers", false).forGetter(deal -> deal.soldiers),
		Codec.LONG.optionalFieldOf("proposedAt", 0L).forGetter(deal -> deal.proposedAt),
		Codec.LONG.optionalFieldOf("hostileSince", RailDeal.NEVER).forGetter(deal -> deal.hostileSince),
		Codec.INT.listOf().optionalFieldOf("openStations", List.of()).forGetter(deal -> List.copyOf(deal.openStations)),
		Codec.INT.listOf().optionalFieldOf("soldierVotes", List.of()).forGetter(deal -> List.copyOf(deal.soldierVotes)),
		PASSAGE.listOf().optionalFieldOf("passages", List.of()).forGetter(deal -> deal.passages)
	).apply(i, (id, line, parties, stage, tracks, soldiers, proposedAt, hostileSince, open, votes, passages) -> {
		RailDeal deal = new RailDeal(id, line);
		deal.parties.addAll(parties);
		deal.stage = stage;
		deal.tracks = tracks;
		deal.soldiers = soldiers;
		deal.proposedAt = proposedAt;
		deal.hostileSince = hostileSince;
		deal.openStations.addAll(open);
		deal.soldierVotes.addAll(votes);
		deal.passages.addAll(passages);
		return deal;
	}));

	private RailDealCodecs() {
	}
}
