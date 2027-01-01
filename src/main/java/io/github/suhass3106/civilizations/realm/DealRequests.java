package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.DealAction;
import io.github.suhass3106.civilizations.rail.RailRoutePlanner;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.ui.view.RailLines;
import io.github.suhass3106.civilizations.ui.view.ViewPart.DealVerb;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

final class DealRequests {
	private static final String NOT_ALLOWED = "civilizations.message.rail_not_yours";

	private DealRequests() {
	}

	static Optional<ActionResult> act(ServerPlayer player, DealAction request) {
		return RealmRequests.withVillage(player, Right.DIPLOMACY, village -> {
			MinecraftServer server = player.level().getServer();
			CivServer civ = CivServer.get(server);
			return Kingdoms.of(civ.state(), village.id)
				.map(own -> act(server, civ, village, own, request))
				.orElseGet(() -> BuildActions.fail(NOT_ALLOWED));
		});
	}

	private static ActionResult act(MinecraftServer server, CivServer civ, Village village, Kingdom own,
			DealAction request) {
		CivWorldState state = civ.state();
		int deal = request.dealId();
		int target = request.target();
		int value = Math.toIntExact(Math.clamp(request.value(), 0, Integer.MAX_VALUE));
		boolean isOn = value != 0;
		return switch (request.verb()) {
			case PROPOSE -> RailLines.realm(state, village.id).contains(value)
				? ordered(server, civ, RailDeals.propose(state, value, target, false))
				: BuildActions.fail(NOT_ALLOWED);
			case ACCEPT -> answer(RailDeals.accept(state, deal, own.id, civ.railSettings()));
			case REFUSE -> {
				RailDeals.refuse(state, deal, own.id);
				yield done();
			}
			case SHARE -> answer(RailDeals.setShare(state, deal, own.id, target, value));
			case TRACKS -> answer(RailDeals.setTracks(state, deal, own.id, value));
			case FEE -> answer(RailDeals.askFee(state, deal, own.id, value));
			case SOLDIERS -> answer(RailDeals.setSoldiers(state, deal, own.id, isOn));
			case STATION -> ordered(server, civ, RailDeals.setStation(state, deal, own.id, target));
			case OPEN -> RailDeals.setOpen(state, deal, own.id, target, isOn) ? done() : BuildActions.fail(NOT_ALLOWED);
			case ALLOW_PASSAGE, REFUSE_PASSAGE -> RailDeals.answerPassage(state, deal, own.id, target,
				request.verb() == DealVerb.ALLOW_PASSAGE)
				? done() : BuildActions.fail(NOT_ALLOWED);
		};
	}

	private static ActionResult ordered(MinecraftServer server, CivServer civ, RailOrders.OrderResult result) {
		return switch (result) {
			case RailOrders.Refused refused -> RailRequests.refused(refused.reason());
			case RailOrders.Ordered ordered -> {
				civ.state().rail.edge(ordered.edgeId()).filter(edge -> edge.status == EdgeStatus.PLANNING)
					.ifPresent(edge -> RailRoutePlanner.submit(server, civ, edge.id));
				yield BuildActions.done("civilizations.message.deal_sent");
			}
		};
	}

	private static ActionResult answer(Optional<String> problem) {
		return problem.map(RailRequests::refused).orElseGet(DealRequests::done);
	}

	private static ActionResult done() {
		return BuildActions.done("civilizations.message.done");
	}
}
