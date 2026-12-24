package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import io.github.suhass3106.civilizations.military.gun.GunRefusal;
import io.github.suhass3106.civilizations.military.gun.GunTableData;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu;
import io.github.suhass3106.civilizations.network.GunPayloads.GunAttach;
import io.github.suhass3106.civilizations.network.GunPayloads.GunDetach;
import io.github.suhass3106.civilizations.network.GunPayloads.GunStyle;
import io.github.suhass3106.civilizations.sim.military.gun.Attachment;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

final class GunWorkbenchView {
	private static final int LEFT_WIDTH = 176;
	private static final int GUN_SIZE = 40;
	private static final int NAME_WIDTH = 118;
	private static final int SWATCH = 9;

	private record Choice(int inventorySlot, String slot, Attachment attachment, GunBuild after) {
	}

	private final GunTableScreen screen;
	private TextBoxComponent name;
	private int selected = -1;

	GunWorkbenchView(GunTableScreen screen) {
		this.screen = screen;
	}

	void build(Theme theme, FlowLayout body) {
		name = null;
		GunTableMenu menu = screen.getMenu();
		FlowLayout left = Sections.column(3);
		left.horizontalSizing(Sizing.fixed(LEFT_WIDTH));
		body.child(left);
		Optional<GunBuild> build = GunParts.build(menu.gun());
		Optional<GunStats> base = build.flatMap(b -> menu.data().base(b.weaponId()));
		if (base.isEmpty()) {
			FlowLayout empty = Sections.row(6);
			empty.child(screen.slot(theme, GunTableMenu.GUN_SLOT));
			empty.child(Sections.text(theme, "ink", "civilizations.gun_table.put_a_gun"));
			left.child(empty);
			return;
		}
		List<Choice> choices = choices(menu.data(), build.get(), base.get());
		Optional<Choice> choice = choices.stream().filter(c -> c.inventorySlot() == selected).findFirst();
		left.child(gunRow(theme, menu, build.get(), base.get(), choice));
		left.child(carried(theme, choices));
		left.child(action(menu, build.get(), choice));
		left.child(nameRow(theme, build.get()));
		left.child(colours(theme, build.get()));
		GunStats before = menu.data().stats(build.get()).orElse(base.get());
		GunStats after = choice.flatMap(c -> menu.data().stats(c.after())).orElse(before);
		body.child(GunNumbers.of(theme, before, after));
	}

	boolean takesKey(KeyEvent event) {
		if (name == null || !name.isFocused()) {
			return false;
		}
		name.keyPressed(event);
		return true;
	}

	private static List<Choice> choices(GunTableData data, GunBuild build, GunStats base) {
		List<ItemStack> carried = Minecraft.getInstance().player.getInventory().getNonEquipmentItems();
		return IntStream.range(0, carried.size()).boxed()
			.filter(i -> !carried.get(i).isEmpty())
			.flatMap(i -> data.attachment(GunParts.id(carried.get(i).getItem()))
				.flatMap(attachment -> choice(i, attachment, build, base)).stream())
			.toList();
	}

	private static Optional<Choice> choice(int inventorySlot, Attachment attachment, GunBuild build, GunStats base) {
		return build.slots(base).stream()
			.sorted(Comparator.comparing(slot -> build.attachments().containsKey(slot)))
			.flatMap(slot -> build.detach(slot).attach(base, slot, attachment)
				.map(after -> new Choice(inventorySlot, slot, attachment, after)).stream())
			.findFirst();
	}

	private FlowLayout gunRow(Theme theme, GunTableMenu menu, GunBuild build, GunStats base, Optional<Choice> choice) {
		FlowLayout row = Sections.row(5);
		row.child(screen.slot(theme, GunTableMenu.GUN_SLOT));
		ItemStack shown = choice.map(c -> GunParts.gun(c.after())).orElse(menu.gun());
		ItemComponent gun = UIComponents.item(shown);
		gun.sizing(Sizing.fixed(GUN_SIZE));
		row.child(gun);
		for (String slot : build.slots(base)) {
			row.child(attached(theme, build, slot));
		}
		return row;
	}

	private FlowLayout attached(Theme theme, GunBuild build, String slot) {
		FlowLayout column = Sections.column(1);
		column.horizontalAlignment(HorizontalAlignment.CENTER);
		column.child(Sections.text(theme, "ink_muted", Component.translatableWithFallback(
			"civilizations.gun_slot." + slot, slot)));
		String id = build.attachments().get(slot);
		FlowLayout box = GunTableScreen.box(theme);
		if (id != null) {
			ItemStack part = GunParts.item(id);
			box.child(Sections.icon(part.getItem(), 16));
			Sections.explain(box, Component.translatable("civilizations.gun_table.take_off", part.getHoverName()));
			box.mouseDown().subscribe((event, doubled) -> {
				ClientPlayNetworking.send(new GunDetach(slot));
				return true;
			});
		}
		column.child(box);
		return column;
	}

	private FlowLayout carried(Theme theme, List<Choice> choices) {
		FlowLayout row = Sections.fixedRow(LEFT_WIDTH, 18, 2);
		if (choices.isEmpty()) {
			row.child(Sections.text(theme, "ink_muted", "civilizations.gun_table.no_attachments"));
		}
		for (Choice choice : choices.subList(0, Math.min(choices.size(), 9))) {
			ItemStack part = GunParts.item(choice.attachment().id());
			FlowLayout box = GunTableScreen.box(theme, Sections.icon(part.getItem(), 16));
			if (choice.inventorySlot() == selected) {
				box.surface(Sections.boxed(theme, "header", "accent"));
			}
			Sections.explain(box, part.getHoverName());
			box.mouseDown().subscribe((event, doubled) -> {
				selected = choice.inventorySlot() == selected ? -1 : choice.inventorySlot();
				screen.refresh();
				return true;
			});
			row.child(box);
		}
		return row;
	}

	private ButtonComponent action(GunTableMenu menu, GunBuild build, Optional<Choice> choice) {
		ButtonComponent button = Sections.button(Component.translatable("civilizations.gun_table.attach"), 90, 14,
			() -> choice.ifPresent(c -> {
				selected = -1;
				ClientPlayNetworking.send(new GunAttach(c.slot(), c.inventorySlot()));
			}));
		Optional<GunRefusal> refusal = menu.data().refusal(build.weaponId());
		button.active(choice.isPresent() && refusal.isEmpty());
		refusal.ifPresent(reason -> Sections.explain(button, reason.text()));
		return button;
	}

	private FlowLayout nameRow(Theme theme, GunBuild build) {
		FlowLayout row = Sections.row(3);
		name = UIComponents.textBox(Sizing.fixed(NAME_WIDTH), build.name());
		name.setMaxLength(GunBuild.LONGEST_NAME);
		name.verticalSizing(Sizing.fixed(14));
		TextBoxComponent box = name;
		row.child(box);
		row.child(Sections.button(Component.translatable("civilizations.gun_table.name"), 50, 14,
			() -> ClientPlayNetworking.send(new GunStyle(build.stockColour(), box.getValue()))));
		return row;
	}

	private FlowLayout colours(Theme theme, GunBuild build) {
		FlowLayout row = Sections.row(2);
		row.child(swatch(theme, build, GunBuild.NO_COLOUR));
		for (DyeColor dye : DyeColor.values()) {
			row.child(swatch(theme, build, ARGB.transparent(dye.getTextureDiffuseColor())));
		}
		return row;
	}

	private FlowLayout swatch(Theme theme, GunBuild build, int colour) {
		FlowLayout swatch = Sections.block(theme, "card", SWATCH - 1, SWATCH);
		int fill = colour == GunBuild.NO_COLOUR ? theme.colour("card") : ARGB.opaque(colour);
		swatch.surface(Surface.flat(fill).and(Surface.outline(
			theme.colour(build.stockColour() == colour ? "accent" : "edge"))));
		if (colour == GunBuild.NO_COLOUR) {
			Sections.explain(swatch, Component.translatable("civilizations.gun_table.natural_wood"));
		}
		swatch.mouseDown().subscribe((event, doubled) -> {
			ClientPlayNetworking.send(new GunStyle(colour, build.name()));
			return true;
		});
		return swatch;
	}
}
