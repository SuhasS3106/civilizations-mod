package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.network.MemberPayloads.CastVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.InvitePlayer;
import io.github.suhass3106.civilizations.network.MemberPayloads.JoinKingdom;
import io.github.suhass3106.civilizations.network.MemberPayloads.LeaveKingdom;
import io.github.suhass3106.civilizations.network.MemberPayloads.MemberState;
import io.github.suhass3106.civilizations.network.MemberPayloads.ProposeVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.RemoveMember;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetPosition;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetReserve;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetRight;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.ui.view.MemberViews;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

public final class MemberSync {
	private static final int INTERVAL_TICKS = 10;
	private static final int SEEN_INTERVAL_TICKS = 1200;
	private static final Map<UUID, MemberState> SENT = new HashMap<>();

	private MemberSync() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(InvitePlayer.TYPE, (p, c) -> invite(c.player(), p));
		ServerPlayNetworking.registerGlobalReceiver(JoinKingdom.TYPE, (p, c) ->
			act(c.player(), actions -> actions.join(p.kingdomId())));
		ServerPlayNetworking.registerGlobalReceiver(LeaveKingdom.TYPE, (p, c) ->
			act(c.player(), MemberActions::leave));
		ServerPlayNetworking.registerGlobalReceiver(RemoveMember.TYPE, (p, c) ->
			act(c.player(), actions -> actions.remove(new PlayerRef(p.player()))));
		ServerPlayNetworking.registerGlobalReceiver(SetPosition.TYPE, (p, c) ->
			act(c.player(), actions -> actions.setPosition(p)));
		ServerPlayNetworking.registerGlobalReceiver(SetRight.TYPE, (p, c) ->
			act(c.player(), actions -> actions.setRight(p)));
		ServerPlayNetworking.registerGlobalReceiver(ProposeVote.TYPE, (p, c) ->
			act(c.player(), actions -> actions.propose(p)));
		ServerPlayNetworking.registerGlobalReceiver(CastVote.TYPE, (p, c) ->
			act(c.player(), actions -> actions.cast(p)));
		ServerPlayNetworking.registerGlobalReceiver(SetReserve.TYPE, (p, c) ->
			act(c.player(), actions -> actions.setReserve(p)));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % SEEN_INTERVAL_TICKS == 0) {
				server.getPlayerList().getPlayers().forEach(MemberSync::seen);
			}
			if (server.getTickCount() % INTERVAL_TICKS == 3) {
				sync(server);
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, packets, server) -> seen(handler.getPlayer()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			seen(handler.getPlayer());
			SENT.remove(handler.getPlayer().getUUID());
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> SENT.clear());
	}

	private static void seen(ServerPlayer player) {
		CivServer civ = CivServer.get(player.level().getServer());
		PlayerRef ref = new PlayerRef(player.getUUID());
		if (Roles.kingdomOf(civ.state(), ref).isPresent()) {
			Members.touchOnline(civ.state(), ref, System.currentTimeMillis());
			civ.markDirty();
		}
	}

	private static void invite(ServerPlayer player, InvitePlayer request) {
		ServerPlayer target = player.level().getServer().getPlayerList().getPlayerByName(request.name().strip());
		act(player, actions -> target == null
			? BuildActions.fail("civilizations.member.not_online", request.name())
			: actions.invite(new PlayerRef(target.getUUID())));
	}

	private static void act(ServerPlayer player, Function<MemberActions, ActionResult> action) {
		if (RealmRequests.throttled(player)) {
			return;
		}
		MinecraftServer server = player.level().getServer();
		CivServer civ = CivServer.get(server);
		ActionResult result = action.apply(new MemberActions(civ.state(), new PlayerRef(player.getUUID()),
			ref -> name(server, ref), System.currentTimeMillis()));
		if (result.ok()) {
			civ.markDirty();
			civ.viewSync().sync(server);
			sync(server);
		}
		RealmRequests.reply(player, Optional.of(result));
	}

	static String name(MinecraftServer server, PlayerRef ref) {
		ServerPlayer online = server.getPlayerList().getPlayer(ref.id());
		return online != null ? online.getName().getString()
			: server.services().nameToIdCache().get(ref.id()).map(NameAndId::name)
				.orElseGet(() -> ref.id().toString().substring(0, 8));
	}

	private static void sync(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!ServerPlayNetworking.canSend(player, MemberState.TYPE)) {
				continue;
			}
			MemberState state = stateOf(server, player);
			if (!state.equals(SENT.getOrDefault(player.getUUID(), MemberState.NONE))) {
				SENT.put(player.getUUID(), state);
				ServerPlayNetworking.send(player, state);
			}
		}
	}

	private static MemberState stateOf(MinecraftServer server, ServerPlayer player) {
		CivServer civ = CivServer.get(server);
		PlayerRef ref = new PlayerRef(player.getUUID());
		return new MemberState(Roles.kingdomOf(civ.state(), ref).flatMap(kingdom -> {
			String era = CivilizationsMod.MILITARY.catalog().era(kingdom.era).theme();
			Set<Integer> known = KingdomKnowledge.metKingdomIds(civ.state(), kingdom);
			return MemberViews.sheet(civ.state(), new MemberViews.Reader(ref, era, id -> name(server, id),
				id -> server.getPlayerList().getPlayer(id.id()) != null, known, System.currentTimeMillis()));
		}), MemberViews.invitations(civ.state(), ref));
	}
}
