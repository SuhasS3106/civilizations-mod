package io.github.suhass3106.civilizations.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.network.MemberPayloads.CastVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.InvitePlayer;
import io.github.suhass3106.civilizations.network.MemberPayloads.JoinKingdom;
import io.github.suhass3106.civilizations.network.MemberPayloads.MemberState;
import io.github.suhass3106.civilizations.network.MemberPayloads.ProposeVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.RemoveMember;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetPosition;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetReserve;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetRight;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.ui.view.MemberSheet;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.Position;
import io.github.suhass3106.civilizations.ui.view.MemberViews.Invitation;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.Test;

class MemberPayloadsTest {
	private static final UUID BEN = new UUID(0, 2);

	private static <T> void roundTrip(StreamCodec<RegistryFriendlyByteBuf, T> codec, T payload) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		codec.encode(buf, payload);
		assertEquals(payload, codec.decode(buf));
		assertEquals(0, buf.readableBytes());
	}

	@Test
	void stateRoundTrips() {
		MemberSheet sheet = new MemberSheet(3, "Arden", "medieval", BEN, Role.CAPTAIN, Set.of(Right.ORDER_OWN), false,
			List.of(new MemberSheet.MemberRow(BEN, "Ben", Position.captain(7), false, 4)),
			List.of(new MemberSheet.VoteRow(9, Vote.Subject.WAR, "Brenn", 12, 1, 2, Optional.of(Ballot.NO)),
				new MemberSheet.VoteRow(10, Vote.Subject.RULER, "Ben", 1, 0, 0, Optional.empty())),
			Map.of(Role.GENERAL, Set.of(Right.RECRUIT, Right.SUPPLIES), Role.MEMBER, Set.of()),
			List.of(new MemberSheet.ArmyRow(7, "First")), List.of(new MemberSheet.ForeignRow(4, "Brenn", true)),
			List.of(new MemberSheet.CraftRow(5, "civilizations:ram", false, Optional.of("at_war")),
				new MemberSheet.CraftRow(6, "civilizations:ram", true, Optional.empty())));
		roundTrip(MemberState.CODEC, new MemberState(Optional.of(sheet), List.of()));
		roundTrip(MemberState.CODEC, new MemberState(Optional.empty(), List.of(new Invitation(3, "Arden"))));
	}

	@Test
	void requestsRoundTrip() {
		roundTrip(InvitePlayer.CODEC, new InvitePlayer("Sixteen_letters_"));
		roundTrip(JoinKingdom.CODEC, new JoinKingdom(3));
		roundTrip(RemoveMember.CODEC, new RemoveMember(BEN));
		roundTrip(SetPosition.CODEC, new SetPosition(BEN, Position.captain(7)));
		roundTrip(SetPosition.CODEC, new SetPosition(BEN, Position.MEMBER));
		roundTrip(SetRight.CODEC, new SetRight(Role.GENERAL, Right.TAXES, true));
		roundTrip(ProposeVote.CODEC, ProposeVote.about(Vote.Subject.PEACE, 4));
		roundTrip(ProposeVote.CODEC, ProposeVote.ruler(BEN));
		roundTrip(CastVote.CODEC, new CastVote(9, Ballot.YES));
		roundTrip(SetReserve.CODEC, new SetReserve(300, true));
	}
}
