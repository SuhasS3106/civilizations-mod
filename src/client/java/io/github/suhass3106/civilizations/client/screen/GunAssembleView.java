package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import io.github.suhass3106.civilizations.military.gun.GunRefusal;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu;
import io.github.suhass3106.civilizations.network.GunPayloads.GunAssemble;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Sizing;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

final class GunAssembleView {
	private static final int LIST_WIDTH = 78;
	private static final int MIDDLE_WIDTH = 96;
	private static final int GUN_SIZE = 48;

	private final GunTableScreen screen;

	GunAssembleView(GunTableScreen screen) {
		this.screen = screen;
	}

	void build(Theme theme, FlowLayout body) {
		GunTableMenu menu = screen.getMenu();
		body.child(guns(menu));
		menu.plan().ifPresent(plan -> {
			Optional<GunBuild> ready = GunParts.assemble(plan, menu.parts());
			body.child(middle(theme, menu, plan, ready));
			menu.data().stats(ready.orElse(GunBuild.plain(plan.weaponId())))
				.ifPresent(stats -> body.child(GunNumbers.of(theme, menu.data().base(plan.weaponId()).orElse(stats), stats)));
		});
	}

	private FlowLayout guns(GunTableMenu menu) {
		FlowLayout list = Sections.column(3);
		List<GunPlan> plans = menu.data().plans();
		for (int i = 0; i < plans.size(); i++) {
			GunPlan plan = plans.get(i);
			int button = GunTableMenu.CHOOSE_BUTTON + i;
			ButtonComponent choice = Sections.button(GunParts.item(plan.weaponId()).getHoverName(), LIST_WIDTH, 18,
				() -> screen.press(button));
			choice.active(menu.plan().filter(plan::equals).isEmpty());
			list.child(choice);
		}
		return list;
	}

	private FlowLayout middle(Theme theme, GunTableMenu menu, GunPlan plan, Optional<GunBuild> ready) {
		FlowLayout middle = Sections.column(3);
		middle.horizontalSizing(Sizing.fixed(MIDDLE_WIDTH));
		middle.horizontalAlignment(HorizontalAlignment.CENTER);
		ItemComponent gun = UIComponents.item(ready.map(GunParts::gun).orElse(GunParts.item(plan.weaponId())));
		gun.sizing(Sizing.fixed(GUN_SIZE));
		middle.child(gun);
		FlowLayout parts = Sections.row(4);
		for (int i = 0; i < plan.parts().size(); i++) {
			FlowLayout part = Sections.column(1);
			part.horizontalAlignment(HorizontalAlignment.CENTER);
			ItemStack wanted = example(plan.parts().get(i));
			ItemComponent icon = UIComponents.item(wanted);
			icon.sizing(Sizing.fixed(10));
			Sections.explain(icon, wanted.getHoverName());
			part.child(icon);
			part.child(screen.slot(theme, i));
			parts.child(part);
		}
		middle.child(parts);
		middle.child(action(menu, plan, ready));
		return middle;
	}

	private static ButtonComponent action(GunTableMenu menu, GunPlan plan, Optional<GunBuild> ready) {
		Optional<GunRefusal> refusal = menu.data().refusal(plan.weaponId())
			.or(() -> ready.isPresent() ? Optional.empty() : Optional.of(GunRefusal.WRONG_PARTS));
		ButtonComponent button = Sections.button(Component.translatable("civilizations.gun_table.put_together"),
			MIDDLE_WIDTH - 6, 18, () -> ClientPlayNetworking.send(new GunAssemble(plan.weaponId())));
		button.active(refusal.isEmpty());
		refusal.ifPresent(reason -> Sections.explain(button, reason.text()));
		return button;
	}

	private static ItemStack example(String part) {
		if (!part.startsWith("#")) {
			return GunParts.item(part);
		}
		return BuiltInRegistries.ITEM.get(TagKey.create(Registries.ITEM, Identifier.parse(part.substring(1))))
			.filter(items -> items.size() > 0).map(items -> new ItemStack(items.get(0))).orElse(ItemStack.EMPTY);
	}
}
