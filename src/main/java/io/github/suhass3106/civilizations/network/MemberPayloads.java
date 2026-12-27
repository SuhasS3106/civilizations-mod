package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.ui.view.MemberSheet;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.ArmyRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.CraftRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.ForeignRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.MemberRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.Position;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.VoteRow;
import io.github.suhass3106.civilizations.ui.view.MemberViews.Invitation;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class MemberPayloads {
	private static final int MAX_PLAYER_NAME = 16;

	public record MemberState(Optional<MemberSheet> sheet, List<Invitation> invitations)
			implements CustomPacketPayload {
		public static final MemberState NONE = new MemberState(Optional.empty(), List.of());
		public static final Type<MemberState> TYPE = typeOf("member_state");
		public static final StreamCodec<RegistryFriendlyByteBuf, MemberState> CODEC = StreamCodec.of(
			(buf, state) -> {
				RealmPartCodec.writeOptional(buf, state.sheet(), MemberPayloads::writeSheet);
				RealmPartCodec.writeList(buf, state.invitations(), (b, invitation) -> {
					b.writeVarInt(invitation.kingdomId());
					b.writeUtf(invitation.kingdomName());
				});
			},
			buf -> new MemberState(RealmPartCodec.readOptional(buf, MemberPayloads::readSheet),
				RealmPartCodec.readList(buf, b -> new Invitation(b.readVarInt(), b.readUtf()))));

		@Override
		public Type<MemberState> type() {
			return TYPE;
		}
	}

	public record InvitePlayer(String name) implements CustomPacketPayload {
		public static final Type<InvitePlayer> TYPE = typeOf("invite_player");
		public static final StreamCodec<RegistryFriendlyByteBuf, InvitePlayer> CODEC = StreamCodec.of(
			(buf, invite) -> buf.writeUtf(invite.name(), MAX_PLAYER_NAME),
			buf -> new InvitePlayer(buf.readUtf(MAX_PLAYER_NAME)));

		@Override
		public Type<InvitePlayer> type() {
			return TYPE;
		}
	}

	public record JoinKingdom(int kingdomId) implements CustomPacketPayload {
		public static final Type<JoinKingdom> TYPE = typeOf("join_kingdom");
		public static final StreamCodec<RegistryFriendlyByteBuf, JoinKingdom> CODEC = StreamCodec.of(
			(buf, join) -> buf.writeVarInt(join.kingdomId()), buf -> new JoinKingdom(buf.readVarInt()));

		@Override
		public Type<JoinKingdom> type() {
			return TYPE;
		}
	}

	public record LeaveKingdom() implements CustomPacketPayload {
		public static final Type<LeaveKingdom> TYPE = typeOf("leave_kingdom");
		public static final StreamCodec<RegistryFriendlyByteBuf, LeaveKingdom> CODEC =
			StreamCodec.unit(new LeaveKingdom());

		@Override
		public Type<LeaveKingdom> type() {
			return TYPE;
		}
	}

	public record RemoveMember(UUID player) implements CustomPacketPayload {
		public static final Type<RemoveMember> TYPE = typeOf("remove_member");
		public static final StreamCodec<RegistryFriendlyByteBuf, RemoveMember> CODEC = StreamCodec.of(
			(buf, remove) -> buf.writeUUID(remove.player()), buf -> new RemoveMember(buf.readUUID()));

		@Override
		public Type<RemoveMember> type() {
			return TYPE;
		}
	}

	public record SetPosition(UUID player, Position position) implements CustomPacketPayload {
		public static final Type<SetPosition> TYPE = typeOf("set_position");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetPosition> CODEC = StreamCodec.of(
			(buf, set) -> {
				buf.writeUUID(set.player());
				writePosition(buf, set.position());
			},
			buf -> new SetPosition(buf.readUUID(), readPosition(buf)));

		@Override
		public Type<SetPosition> type() {
			return TYPE;
		}
	}

	public record SetRight(Role role, Right right, boolean allowed) implements CustomPacketPayload {
		public static final Type<SetRight> TYPE = typeOf("set_right");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetRight> CODEC = StreamCodec.of(
			(buf, set) -> {
				buf.writeEnum(set.role());
				buf.writeEnum(set.right());
				buf.writeBoolean(set.allowed());
			},
			buf -> new SetRight(buf.readEnum(Role.class), buf.readEnum(Right.class), buf.readBoolean()));

		@Override
		public Type<SetRight> type() {
			return TYPE;
		}
	}

	public record ProposeVote(Vote.Subject subject, int otherKingdomId, Optional<UUID> candidate)
			implements CustomPacketPayload {
		public static final Type<ProposeVote> TYPE = typeOf("propose_vote");
		public static final StreamCodec<RegistryFriendlyByteBuf, ProposeVote> CODEC = StreamCodec.of(
			(buf, propose) -> {
				buf.writeEnum(propose.subject());
				buf.writeVarInt(propose.otherKingdomId());
				RealmPartCodec.writeOptional(buf, propose.candidate(), (b, id) -> b.writeUUID(id));
			},
			buf -> new ProposeVote(buf.readEnum(Vote.Subject.class), buf.readVarInt(),
				RealmPartCodec.readOptional(buf, b -> b.readUUID())));

		public static ProposeVote about(Vote.Subject subject, int otherKingdomId) {
			return new ProposeVote(subject, otherKingdomId, Optional.empty());
		}

		public static ProposeVote ruler(UUID candidate) {
			return new ProposeVote(Vote.Subject.RULER, 0, Optional.of(candidate));
		}

		@Override
		public Type<ProposeVote> type() {
			return TYPE;
		}
	}

	public record CastVote(int voteId, Ballot ballot) implements CustomPacketPayload {
		public static final Type<CastVote> TYPE = typeOf("cast_vote");
		public static final StreamCodec<RegistryFriendlyByteBuf, CastVote> CODEC = StreamCodec.of(
			(buf, cast) -> {
				buf.writeVarInt(cast.voteId());
				buf.writeEnum(cast.ballot());
			},
			buf -> new CastVote(buf.readVarInt(), buf.readEnum(Ballot.class)));

		@Override
		public Type<CastVote> type() {
			return TYPE;
		}
	}

	public record SetReserve(int craftId, boolean inReserve) implements CustomPacketPayload {
		public static final Type<SetReserve> TYPE = typeOf("set_reserve");
		public static final StreamCodec<RegistryFriendlyByteBuf, SetReserve> CODEC = StreamCodec.of(
			(buf, set) -> {
				buf.writeVarInt(set.craftId());
				buf.writeBoolean(set.inReserve());
			},
			buf -> new SetReserve(buf.readVarInt(), buf.readBoolean()));

		@Override
		public Type<SetReserve> type() {
			return TYPE;
		}
	}

	private MemberPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	private static void writePosition(FriendlyByteBuf buf, Position position) {
		buf.writeEnum(position.role());
		RealmPartCodec.writeOptional(buf, position.armyId(), FriendlyByteBuf::writeVarInt);
	}

	private static Position readPosition(FriendlyByteBuf buf) {
		return new Position(buf.readEnum(Role.class), RealmPartCodec.readOptional(buf, FriendlyByteBuf::readVarInt));
	}

	private static void writeRights(FriendlyByteBuf buf, Set<Right> rights) {
		RealmPartCodec.writeList(buf, rights.stream().sorted().toList(), FriendlyByteBuf::writeEnum);
	}

	private static Set<Right> readRights(FriendlyByteBuf buf) {
		return Set.copyOf(RealmPartCodec.readList(buf, b -> b.readEnum(Right.class)));
	}

	private static void writeSheet(FriendlyByteBuf buf, MemberSheet sheet) {
		buf.writeVarInt(sheet.kingdomId());
		buf.writeUtf(sheet.kingdomName());
		buf.writeUtf(sheet.era());
		buf.writeUUID(sheet.me());
		buf.writeEnum(sheet.myRole());
		writeRights(buf, sheet.myRights());
		buf.writeBoolean(sheet.rulerDecides());
		RealmPartCodec.writeList(buf, sheet.members(), (b, row) -> {
			b.writeUUID(row.id());
			b.writeUtf(row.name());
			writePosition(b, row.position());
			b.writeBoolean(row.online());
			b.writeVarInt(row.daysAway());
		});
		RealmPartCodec.writeList(buf, sheet.votes(), (b, row) -> {
			b.writeVarInt(row.id());
			b.writeEnum(row.subject());
			b.writeUtf(row.about());
			b.writeVarInt(row.hoursLeft());
			b.writeVarInt(row.yes());
			b.writeVarInt(row.no());
			RealmPartCodec.writeOptional(b, row.mine(), FriendlyByteBuf::writeEnum);
		});
		RealmPartCodec.writeList(buf, List.copyOf(sheet.roleRights().entrySet()), (b, entry) -> {
			b.writeEnum(entry.getKey());
			writeRights(b, entry.getValue());
		});
		RealmPartCodec.writeList(buf, sheet.armies(), (b, row) -> {
			b.writeVarInt(row.id());
			b.writeUtf(row.name());
		});
		RealmPartCodec.writeList(buf, sheet.foreign(), (b, row) -> {
			b.writeVarInt(row.kingdomId());
			b.writeUtf(row.name());
			b.writeBoolean(row.atWar());
		});
		RealmPartCodec.writeList(buf, sheet.crafts(), (b, row) -> {
			b.writeVarInt(row.id());
			b.writeUtf(row.unitId());
			b.writeBoolean(row.inReserve());
			RealmPartCodec.writeOptional(b, row.refusal(), FriendlyByteBuf::writeUtf);
		});
	}

	private static MemberSheet readSheet(FriendlyByteBuf buf) {
		return new MemberSheet(buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readUUID(),
			buf.readEnum(Role.class), readRights(buf), buf.readBoolean(),
			RealmPartCodec.readList(buf, b -> new MemberRow(b.readUUID(), b.readUtf(), readPosition(b),
				b.readBoolean(), b.readVarInt())),
			RealmPartCodec.readList(buf, b -> new VoteRow(b.readVarInt(), b.readEnum(Vote.Subject.class), b.readUtf(),
				b.readVarInt(), b.readVarInt(), b.readVarInt(),
				RealmPartCodec.readOptional(b, c -> c.readEnum(Ballot.class)))),
			readRoleRights(buf),
			RealmPartCodec.readList(buf, b -> new ArmyRow(b.readVarInt(), b.readUtf())),
			RealmPartCodec.readList(buf, b -> new ForeignRow(b.readVarInt(), b.readUtf(), b.readBoolean())),
			RealmPartCodec.readList(buf, b -> new CraftRow(b.readVarInt(), b.readUtf(), b.readBoolean(),
				RealmPartCodec.readOptional(b, c -> c.readUtf()))));
	}

	private static Map<Role, Set<Right>> readRoleRights(FriendlyByteBuf buf) {
		Map<Role, Set<Right>> rights = new EnumMap<>(Role.class);
		RealmPartCodec.readList(buf, b -> Map.entry(b.readEnum(Role.class), readRights(b)))
			.forEach(entry -> rights.put(entry.getKey(), entry.getValue()));
		return rights;
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(MemberState.TYPE, MemberState.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(InvitePlayer.TYPE, InvitePlayer.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(JoinKingdom.TYPE, JoinKingdom.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(LeaveKingdom.TYPE, LeaveKingdom.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RemoveMember.TYPE, RemoveMember.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetPosition.TYPE, SetPosition.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetRight.TYPE, SetRight.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ProposeVote.TYPE, ProposeVote.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(CastVote.TYPE, CastVote.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetReserve.TYPE, SetReserve.CODEC);
	}
}
