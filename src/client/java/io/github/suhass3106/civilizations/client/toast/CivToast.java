package io.github.suhass3106.civilizations.client.toast;

import io.github.suhass3106.civilizations.client.input.CivKeys;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.screen.section.MembersSection;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildingToast;
import io.github.suhass3106.civilizations.network.RealmPayloads.HintToast;
import io.github.suhass3106.civilizations.ui.view.MemberSheet.VoteRow;
import io.github.suhass3106.civilizations.ui.view.MemberViews.Invitation;
import io.wispforest.owo.ui.base.BaseOwoToast;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Size;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import java.time.Duration;
import net.minecraft.client.gui.components.toasts.Toast.Visibility;
import net.minecraft.network.chat.Component;

public final class CivToast extends BaseOwoToast<FlowLayout> {
	private static final int WIDTH = 200;
	private static final int TEXT_INSET = 12;
	private static final long SHOWN_MILLIS = Duration.ofSeconds(5).toMillis();
	private static final int LAYOUT_MAX_HEIGHT = 1024;

	private CivToast(Component text) {
		super(() -> content(text), shownFor(SHOWN_MILLIS));
		rootComponent.inflate(Size.of(WIDTH, LAYOUT_MAX_HEIGHT));
	}

	@Override
	public float yPos(int firstSlotIndex) {
		return ToastSlots.top(firstSlotIndex);
	}

	private static VisibilityPredicate<FlowLayout> shownFor(long millis) {
		long[] firstSeen = {-1};
		return (toast, ignored) -> {
			long now = System.currentTimeMillis();
			if (firstSeen[0] < 0) {
				firstSeen[0] = now;
			}
			return now - firstSeen[0] < millis ? Visibility.SHOW : Visibility.HIDE;
		};
	}

	public static CivToast building(BuildingToast toast) {
		return new CivToast(Component.translatable("civilizations.toast." + toast.kind(),
			Sections.buildingName(toast.definitionId()), toast.level()));
	}

	public static CivToast hint(HintToast toast) {
		return new CivToast(Component.translatable("civilizations.hint." + toast.hintId(),
			CivKeys.ROYAL.getTranslatedKeyMessage()));
	}

	public static CivToast vote(VoteRow vote) {
		return new CivToast(Component.translatable("civilizations.vote.toast", MembersSection.subject(vote),
			CivKeys.ROYAL.getTranslatedKeyMessage()));
	}

	public static CivToast invitation(Invitation invitation) {
		return new CivToast(Component.translatable("civilizations.member.toast", invitation.kingdomName(),
			CivKeys.ROYAL.getTranslatedKeyMessage()));
	}

	private static FlowLayout content(Component text) {
		Theme theme = Theme.current();
		FlowLayout box = UIContainers.verticalFlow(Sizing.fixed(WIDTH), Sizing.content());
		box.surface(Surface.flat(theme.colour("panel")).and(Surface.outline(theme.colour("accent"))));
		box.padding(Insets.of(TEXT_INSET / 2));
		box.allowOverflow(true);
		box.child(Sections.text(theme, "ink", text).maxWidth(WIDTH - TEXT_INSET));
		return box;
	}
}
