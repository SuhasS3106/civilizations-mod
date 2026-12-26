package io.github.suhass3106.civilizations.client.realm;

import io.github.suhass3106.civilizations.client.screen.MembersScreen;
import io.github.suhass3106.civilizations.client.screen.PreCrownScreen;
import io.github.suhass3106.civilizations.client.screen.RoyalScreen;
import io.github.suhass3106.civilizations.client.screen.section.MembersSection;
import io.github.suhass3106.civilizations.client.toast.CivToast;
import io.github.suhass3106.civilizations.network.MemberPayloads.MemberState;
import io.github.suhass3106.civilizations.ui.view.MemberNews;
import io.github.suhass3106.civilizations.ui.view.MemberSheet;
import io.github.suhass3106.civilizations.ui.view.MemberViews.Invitation;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ClientMembers {
	private static MemberState state = MemberState.NONE;

	private ClientMembers() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(MemberState.TYPE,
			(payload, context) -> context.client().execute(() -> accept(payload, context.client())));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> state = MemberState.NONE);
	}

	public static Optional<MemberSheet> sheet() {
		return state.sheet();
	}

	public static List<Invitation> invitations() {
		return state.invitations();
	}

	private static void accept(MemberState next, Minecraft client) {
		MemberNews.newVotes(state.sheet(), next.sheet()).forEach(vote -> {
			MembersSection.showVotes();
			client.gui.toastManager().addToast(CivToast.vote(vote));
		});
		MemberNews.newInvitations(state.invitations(), next.invitations()).forEach(invitation ->
			client.gui.toastManager().addToast(CivToast.invitation(invitation)));
		state = next;
		Screen screen = client.gui.screen();
		if (screen instanceof RoyalScreen royal) {
			royal.onMembers();
		} else if (screen instanceof MembersScreen members) {
			members.onMembers();
		} else if (screen instanceof PreCrownScreen && next.sheet().isPresent()) {
			client.gui.setScreen(new MembersScreen());
		}
	}
}
