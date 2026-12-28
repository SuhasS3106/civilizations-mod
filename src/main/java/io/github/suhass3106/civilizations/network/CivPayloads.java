package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public final class CivPayloads {
	public record TemplateBlock(BlockPos pos, int stateId) {
		static final StreamCodec<RegistryFriendlyByteBuf, TemplateBlock> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, TemplateBlock::pos,
			ByteBufCodecs.VAR_INT, TemplateBlock::stateId,
			TemplateBlock::new);
	}

	public record Price(String good, long amount) {
		static final StreamCodec<RegistryFriendlyByteBuf, Price> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, Price::good,
			ByteBufCodecs.VAR_LONG, Price::amount,
			Price::new);
	}

	public record PlacementStart(String definitionId, int level, Vec3i size, List<TemplateBlock> blocks,
			BlockPos entrance, int buffer, List<Price> cost, long demolitionCoins, double approvalDrop)
			implements CustomPacketPayload {
		public static final Type<PlacementStart> TYPE = typeOf("placement_start");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlacementStart> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PlacementStart::definitionId,
			ByteBufCodecs.VAR_INT, PlacementStart::level,
			Vec3i.STREAM_CODEC, PlacementStart::size,
			TemplateBlock.CODEC.apply(ByteBufCodecs.list()), PlacementStart::blocks,
			BlockPos.STREAM_CODEC, PlacementStart::entrance,
			ByteBufCodecs.VAR_INT, PlacementStart::buffer,
			Price.CODEC.apply(ByteBufCodecs.list()), PlacementStart::cost,
			ByteBufCodecs.VAR_LONG, PlacementStart::demolitionCoins,
			ByteBufCodecs.DOUBLE, PlacementStart::approvalDrop,
			PlacementStart::new);

		@Override
		public Type<PlacementStart> type() {
			return TYPE;
		}
	}

	public record PlacementQuery(String definitionId, int level, BlockPos origin, int rotation)
			implements CustomPacketPayload {
		public static final Type<PlacementQuery> TYPE = typeOf("placement_query");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlacementQuery> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PlacementQuery::definitionId,
			ByteBufCodecs.VAR_INT, PlacementQuery::level,
			BlockPos.STREAM_CODEC, PlacementQuery::origin,
			ByteBufCodecs.VAR_INT, PlacementQuery::rotation,
			PlacementQuery::new);

		@Override
		public Type<PlacementQuery> type() {
			return TYPE;
		}
	}

	public record PlacementVerdict(BlockPos origin, int rotation, List<String> problems, int overlapped,
			List<BlockPos> trackBoxes, List<BlockPos> blockerBoxes, boolean claimsLand, int placedY,
			List<BlockPos> pathBoxes)
			implements CustomPacketPayload {
		public static final Type<PlacementVerdict> TYPE = typeOf("placement_verdict");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlacementVerdict> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, PlacementVerdict::origin,
			ByteBufCodecs.VAR_INT, PlacementVerdict::rotation,
			ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlacementVerdict::problems,
			ByteBufCodecs.VAR_INT, PlacementVerdict::overlapped,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), PlacementVerdict::trackBoxes,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), PlacementVerdict::blockerBoxes,
			ByteBufCodecs.BOOL, PlacementVerdict::claimsLand,
			ByteBufCodecs.VAR_INT, PlacementVerdict::placedY,
			BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), PlacementVerdict::pathBoxes,
			PlacementVerdict::new);

		public PlacementVerdict(BlockPos origin, int rotation, List<String> problems, int overlapped) {
			this(origin, rotation, problems, overlapped, List.of(), List.of(), false, origin.getY(), List.of());
		}

		public BlockPos shownAt(BlockPos aimed) {
			return placedY == origin.getY() ? aimed : aimed.atY(placedY);
		}

		@Override
		public Type<PlacementVerdict> type() {
			return TYPE;
		}
	}

	public record PlacementConfirm(String definitionId, int level, BlockPos origin, int rotation,
			boolean demolishConfirmed) implements CustomPacketPayload {
		public static final Type<PlacementConfirm> TYPE = typeOf("placement_confirm");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlacementConfirm> CODEC = StreamCodec.composite(
			ByteBufCodecs.STRING_UTF8, PlacementConfirm::definitionId,
			ByteBufCodecs.VAR_INT, PlacementConfirm::level,
			BlockPos.STREAM_CODEC, PlacementConfirm::origin,
			ByteBufCodecs.VAR_INT, PlacementConfirm::rotation,
			ByteBufCodecs.BOOL, PlacementConfirm::demolishConfirmed,
			PlacementConfirm::new);

		@Override
		public Type<PlacementConfirm> type() {
			return TYPE;
		}
	}

	public record PlacementEnd(boolean ordered, String message) implements CustomPacketPayload {
		public static final Type<PlacementEnd> TYPE = typeOf("placement_end");
		public static final StreamCodec<RegistryFriendlyByteBuf, PlacementEnd> CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, PlacementEnd::ordered,
			ByteBufCodecs.STRING_UTF8, PlacementEnd::message,
			PlacementEnd::new);

		@Override
		public Type<PlacementEnd> type() {
			return TYPE;
		}
	}

	private CivPayloads() {
	}

	private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> typeOf(String name) {
		return new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(PlacementStart.TYPE, PlacementStart.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlacementVerdict.TYPE, PlacementVerdict.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(PlacementEnd.TYPE, PlacementEnd.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(RailSyncPayload.TYPE, RailSyncPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(RiverTilePayload.TYPE, RiverTilePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(TelegraphWires.TYPE, TelegraphWires.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BuilderDebugPayload.TYPE, BuilderDebugPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(RailDebugPayload.TYPE, RailDebugPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BattleBenchPayload.TYPE, BattleBenchPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PlacementQuery.TYPE, PlacementQuery.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(PlacementConfirm.TYPE, PlacementConfirm.CODEC);
		GunPayloads.register();
		TiredStage.register();
		SquadSeen.register();
		CraftPayloads.register();
		SeatPayloads.register();
		RemotePayloads.register();
		AirPayloads.register();
	}
}
