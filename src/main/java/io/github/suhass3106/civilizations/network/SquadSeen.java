package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.military.news.SquadSight.Statistics;
import java.util.Locale;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SquadSeen(String unit, int size, boolean exact, String state, String relation)
		implements CustomPacketPayload {
	public static final SquadSeen NOTHING = new SquadSeen("", 0, false, "", "");
	public static final Type<SquadSeen> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "squad_seen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SquadSeen> CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, SquadSeen::unit,
		ByteBufCodecs.VAR_INT, SquadSeen::size,
		ByteBufCodecs.BOOL, SquadSeen::exact,
		ByteBufCodecs.STRING_UTF8, SquadSeen::state,
		ByteBufCodecs.STRING_UTF8, SquadSeen::relation,
		SquadSeen::new);

	public static SquadSeen of(Statistics statistics) {
		return new SquadSeen(statistics.unitId(), statistics.size(), statistics.exact(),
			statistics.state().name().toLowerCase(Locale.ROOT),
			statistics.relation().name().toLowerCase(Locale.ROOT));
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
	}

	@Override
	public Type<SquadSeen> type() {
		return TYPE;
	}
}
