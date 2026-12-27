package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.MemberPayloads.CastVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.InvitePlayer;
import io.github.suhass3106.civilizations.network.MemberPayloads.LeaveKingdom;
import io.github.suhass3106.civilizations.network.MemberPayloads.ProposeVote;
import io.github.suhass3106.civilizations.network.MemberPayloads.RemoveMember;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetPosition;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetReserve;
import io.github.suhass3106.civilizations.network.MemberPayloads.SetRight;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.ui.view.MemberSheet;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.CraftRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.ForeignRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.MemberRow;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.VoteRow;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public final class MembersSection {
	private enum Page {
		MEMBERS,
		VOTES,
		RIGHTS,
		RESERVE
	}

	private static final String TEXT = "civilizations.member.";
	private static final String VOTE = "civilizations.vote.";
	private static final String RESERVE = "civilizations.reserve.";
	private static final List<Role> ROLES = List.of(Role.MEMBER, Role.CAPTAIN, Role.GENERAL, Role.RULER);
	private static final int GAP = 4;
	private static final int PAGES = Page.values().length;
	private static final int PAGE_BUTTON = (Sections.WIDTH - (PAGES - 1) * GAP) / PAGES;
	private static final int BAR = 16;
	private static final int LINE = 18;
	private static final int BUTTON = 14;
	private static final int MAX_NAME = 16;
	private static final int NAME_WIDTH = 96;
	private static final int POSITION_WIDTH = 104;
	private static final int SEEN_WIDTH = 74;
	private static final int REMOVE_WIDTH = 56;
	private static final int BALLOT_WIDTH = 52;
	private static final int PROPOSE_WIDTH = 120;
	private static final int RIGHT_WIDTH = 120;
	private static final int CELL_WIDTH = 52;

	private static Page page = Page.MEMBERS;
	private static String armed = "";
	private static String invited = "";

	private final MemberSheet sheet;
	private final Theme theme;
	private final int height;
	private final Runnable refill;

	private MembersSection(MemberSheet sheet, int height, Runnable refill) {
		this.sheet = sheet;
		this.theme = Theme.forEra(sheet.era());
		this.height = height;
		this.refill = refill;
	}

	public static FlowLayout build(MemberSheet sheet, int height, Runnable refill) {
		return new MembersSection(sheet, height, refill).root();
	}

	public static void showVotes() {
		page = Page.VOTES;
	}

	public static void disarm() {
		armed = "";
	}

	private FlowLayout root() {
		FlowLayout root = Sections.column(GAP);
		root.child(pages());
		root.child(switch (page) {
			case MEMBERS -> members();
			case VOTES -> votes();
			case RIGHTS -> rights();
			case RESERVE -> reserve();
		});
		return root;
	}

	private FlowLayout pages() {
		FlowLayout bar = Sections.fixedRow(Sections.WIDTH, BAR, GAP);
		for (Page each : Page.values()) {
			Component label = each == Page.VOTES
				? Component.translatable(TEXT + "page.votes", sheet.votes().size())
				: Component.translatable(TEXT + "page." + key(each));
			ButtonComponent button = Sections.button(label, PAGE_BUTTON, BAR, () -> {
				page = each;
				disarm();
				refill.run();
			});
			button.active(page != each);
			bar.child(button);
		}
		return bar;
	}

	private static String key(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	private static void send(CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	private ButtonComponent confirmed(String action, Component label, int width, CustomPacketPayload payload) {
		boolean ready = armed.equals(action);
		return Sections.button(ready ? Component.translatable(TEXT + "confirm") : label, width, BUTTON, () -> {
			armed = ready ? "" : action;
			if (ready) {
				send(payload);
			}
			refill.run();
		});
	}

	private FlowLayout members() {
		FlowLayout page = Sections.column(GAP);
		FlowLayout rows = Sections.column(1);
		for (int i = 0; i < sheet.members().size(); i++) {
			rows.child(member(i, sheet.members().get(i)));
		}
		page.child(Sections.scroll(theme, height - 2 * (BAR + GAP), rows));
		FlowLayout bar = Sections.fixedRow(Sections.WIDTH, BAR, GAP);
		if (sheet.mayInvite()) {
			TextBoxComponent name = UIComponents.textBox(Sizing.fixed(NAME_WIDTH), invited);
			name.setMaxLength(MAX_NAME);
			name.onChanged().subscribe(text -> invited = text);
			bar.child(name);
			bar.child(Sections.button(Component.translatable(TEXT + "invite"), BALLOT_WIDTH, BUTTON, () -> {
				send(new InvitePlayer(invited));
				invited = "";
				refill.run();
			}));
		}
		if (sheet.mayLeave()) {
			bar.child(confirmed("leave", Component.translatable(TEXT + "leave"), PROPOSE_WIDTH, new LeaveKingdom()));
		}
		page.child(bar);
		return page;
	}

	private FlowLayout member(int index, MemberRow row) {
		FlowLayout line = Sections.stripedRow(theme, index, LINE, GAP);
		line.child(Sections.cell(theme, row.id().equals(sheet.me()) ? "head" : "ink", Component.literal(row.name()),
			NAME_WIDTH));
		line.child(sheet.mayChange(row)
			? Sections.button(position(row), POSITION_WIDTH, BUTTON,
				() -> send(new SetPosition(row.id(), sheet.nextPosition(row))))
			: Sections.cell(theme, "ink", position(row), POSITION_WIDTH));
		line.child(Sections.cell(theme, row.online() ? "positive" : "ink_muted", seen(row), SEEN_WIDTH));
		if (sheet.mayRemove(row)) {
			line.child(confirmed("remove " + row.id(), Component.translatable(TEXT + "remove"), REMOVE_WIDTH,
				new RemoveMember(row.id())));
		}
		return line;
	}

	private Component position(MemberRow row) {
		return sheet.armyOf(row).<Component>map(army -> Component.translatable(TEXT + "captain_of", army.name()))
			.orElseGet(() -> role(row.position().role()));
	}

	private static Component role(Role role) {
		return Component.translatable("civilizations.role." + key(role));
	}

	private static Component seen(MemberRow row) {
		if (row.online()) {
			return Component.translatable(TEXT + "online");
		}
		return row.daysAway() == 0 ? Component.translatable(TEXT + "away_today")
			: Component.translatable(TEXT + "away_days", row.daysAway());
	}

	private FlowLayout votes() {
		FlowLayout rows = Sections.column(2);
		if (sheet.votes().isEmpty()) {
			rows.child(Sections.cell(theme, "ink_muted", Component.translatable(VOTE + "none"), Sections.ROW_WIDTH));
		}
		sheet.votes().forEach(vote -> rows.child(vote(vote)));
		if (sheet.mayPropose()) {
			rows.child(Sections.text(theme, "head", TEXT + (sheet.rulerDecides() ? "decide" : "propose")));
			int index = 0;
			for (ForeignRow kingdom : sheet.foreign()) {
				rows.child(foreign(index++, kingdom));
			}
			for (MemberRow member : sheet.members().stream().filter(sheet::mayProposeRuler).toList()) {
				rows.child(proposal(index++, member.name(), VOTE + "propose.ruler",
					ProposeVote.ruler(member.id())));
			}
		}
		FlowLayout page = Sections.column(0);
		page.child(Sections.scroll(theme, height - BAR - GAP, rows));
		return page;
	}

	private FlowLayout vote(VoteRow vote) {
		FlowLayout card = Sections.card(theme, Sections.ROW_WIDTH, 2 * LINE + GAP);
		card.padding(Insets.of(3, 3, 5, 5));
		card.child(Sections.text(theme, "head", subject(vote)));
		FlowLayout line = Sections.fixedRow(Sections.ROW_WIDTH - 10, BUTTON, GAP);
		line.child(ballot(vote, Ballot.YES));
		line.child(ballot(vote, Ballot.NO));
		line.child(Sections.text(theme, "ink", Component.translatable(VOTE + "result", vote.yes(), vote.no())));
		line.child(Sections.text(theme, "ink_muted", Component.translatable(VOTE + "time_left", vote.hoursLeft())));
		card.child(line);
		return card;
	}

	public static Component subject(VoteRow vote) {
		return Component.translatable(VOTE + "subject." + key(vote.subject()), vote.about());
	}

	private ButtonComponent ballot(VoteRow vote, Ballot ballot) {
		ButtonComponent button = Sections.button(Component.translatable(VOTE + key(ballot)), BALLOT_WIDTH, BUTTON,
			() -> send(new CastVote(vote.id(), ballot)));
		button.active(vote.mine().filter(mine -> mine == ballot).isEmpty());
		return button;
	}

	private FlowLayout foreign(int index, ForeignRow kingdom) {
		Vote.Subject subject = kingdom.atWar() ? Vote.Subject.PEACE : Vote.Subject.WAR;
		return proposal(index, kingdom.name(), VOTE + "propose." + key(subject),
			ProposeVote.about(subject, kingdom.kingdomId()));
	}

	private FlowLayout proposal(int index, String name, String label, ProposeVote payload) {
		FlowLayout line = Sections.stripedRow(theme, index, LINE, GAP);
		line.child(Sections.cell(theme, "ink", Component.literal(name),
			Sections.ROW_WIDTH - PROPOSE_WIDTH - 3 * GAP));
		line.child(confirmed(payload.toString(), Component.translatable(label), PROPOSE_WIDTH, payload));
		return line;
	}

	private FlowLayout rights() {
		FlowLayout page = Sections.column(2);
		FlowLayout head = Sections.fixedRow(Sections.ROW_WIDTH, BUTTON, GAP);
		head.child(Sections.cell(theme, "ink_muted", Component.translatable(TEXT + "right"), RIGHT_WIDTH));
		ROLES.forEach(role -> head.child(Sections.cell(theme, "head", role(role), CELL_WIDTH)));
		page.child(head);
		FlowLayout rows = Sections.column(1);
		for (Right right : Right.values()) {
			FlowLayout line = Sections.stripedRow(theme, right.ordinal(), LINE, GAP);
			line.child(Sections.cell(theme, "ink", Component.translatable("civilizations.right." + key(right)),
				RIGHT_WIDTH));
			ROLES.forEach(role -> line.child(right(role, right)));
			rows.child(line);
		}
		page.child(Sections.scroll(theme, height - BAR - BUTTON - GAP - 2, rows));
		return page;
	}

	private FlowLayout reserve() {
		FlowLayout rows = Sections.column(1);
		if (sheet.crafts().isEmpty()) {
			rows.child(Sections.cell(theme, "ink_muted", Component.translatable(RESERVE + "none"), Sections.ROW_WIDTH));
		}
		for (int i = 0; i < sheet.crafts().size(); i++) {
			rows.child(craft(i, sheet.crafts().get(i)));
		}
		FlowLayout page = Sections.column(0);
		page.child(Sections.scroll(theme, height - BAR - GAP, rows));
		return page;
	}

	private FlowLayout craft(int index, CraftRow craft) {
		FlowLayout line = Sections.stripedRow(theme, index, LINE, GAP);
		line.child(Sections.cell(theme, "ink", Component.translatable(RESERVE + "craft",
			ReadableIds.unit(craft.unitId()), craft.id()), POSITION_WIDTH));
		line.child(Sections.cell(theme, craft.inReserve() ? "ink_muted" : "positive",
			Component.translatable(RESERVE + (craft.inReserve() ? "sleeps" : "ready")), SEEN_WIDTH));
		ButtonComponent button = Sections.button(
			Component.translatable(RESERVE + (craft.inReserve() ? "wake" : "put")), PROPOSE_WIDTH, BUTTON,
			() -> send(new SetReserve(craft.id(), !craft.inReserve())));
		button.active(sheet.mayChange(craft));
		craft.refusal().ifPresent(reason ->
			button.tooltip(Component.translatable(RESERVE + "refused." + reason)));
		line.child(button);
		return line;
	}

	private FlowLayout right(Role role, Right right) {
		boolean allowed = sheet.rightsOf(role).contains(right);
		Component text = Component.translatable(VOTE + (allowed ? "yes" : "no"));
		FlowLayout cell = Sections.fixedRow(CELL_WIDTH, BUTTON, 0);
		cell.child(sheet.maySetRights() && !MemberSheet.isFixed(role, right)
			? Sections.button(text, CELL_WIDTH - GAP, BUTTON, () -> send(new SetRight(role, right, !allowed)))
			: Sections.text(theme, allowed ? "positive" : "ink_muted", text));
		return cell;
	}
}
