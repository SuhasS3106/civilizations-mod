package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu;
import io.github.suhass3106.civilizations.military.gun.GunTableMenu.Mode;
import io.wispforest.owo.ui.base.BaseOwoContainerScreen;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.OwoUIAdapter;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class GunTableScreen extends BaseOwoContainerScreen<FlowLayout, GunTableMenu> {
	static final int BODY_WIDTH = 300;
	static final int BODY_HEIGHT = 116;
	private static final int HEADER_HEIGHT = 20;
	private static final int TAB_WIDTH = 76;
	private static final int CELL = 18;
	private static final int COLUMNS = 9;
	private static final int ROWS = 4;
	private static final int PADDING = 5;
	private static final int FRAME_WIDTH = BODY_WIDTH + 2 * PADDING;
	private static final int FRAME_HEIGHT = HEADER_HEIGHT + BODY_HEIGHT + ROWS * CELL + 4 * PADDING;

	private record Shown(Mode mode, String plan, List<ItemStack> table, List<ItemStack> carried) {
		private boolean isSame(Shown other) {
			return other != null && mode == other.mode && plan.equals(other.plan)
				&& ItemStack.listMatches(table, other.table) && ItemStack.listMatches(carried, other.carried);
		}
	}

	private final GunAssembleView assemble = new GunAssembleView(this);
	private final GunWorkbenchView workbench = new GunWorkbenchView(this);
	private FlowLayout frame;
	private Shown shown;

	public GunTableScreen(GunTableMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, FRAME_WIDTH, FRAME_HEIGHT);
	}

	@Override
	protected OwoUIAdapter<FlowLayout> createAdapter() {
		return OwoUIAdapter.create(this, UIContainers::verticalFlow);
	}

	@Override
	protected void build(FlowLayout root) {
		root.surface(Surface.VANILLA_TRANSLUCENT);
		root.alignment(HorizontalAlignment.CENTER, VerticalAlignment.CENTER);
		frame = UIContainers.verticalFlow(Sizing.fixed(FRAME_WIDTH), Sizing.fixed(FRAME_HEIGHT));
		frame.surface(Sections.boxed(Theme.current(), "frame", "frame_edge"));
		frame.padding(Insets.of(PADDING));
		frame.gap(PADDING);
		frame.horizontalAlignment(HorizontalAlignment.CENTER);
		root.child(frame);
		refresh();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (frame != null && !now().isSame(shown)) {
			refresh();
		}
	}

	private Shown now() {
		List<ItemStack> table = IntStream.range(0, GunTableMenu.OWN_SLOTS)
			.mapToObj(i -> menu.getSlot(i).getItem().copy()).toList();
		List<ItemStack> carried = minecraft.player.getInventory().getNonEquipmentItems().stream()
			.map(ItemStack::copy).toList();
		return new Shown(menu.mode(), menu.plan().map(plan -> plan.weaponId()).orElse(""), table, carried);
	}

	void refresh() {
		shown = now();
		Theme theme = Theme.current();
		frame.clearChildren();
		frame.child(header(theme));
		FlowLayout body = UIContainers.horizontalFlow(Sizing.fixed(BODY_WIDTH), Sizing.fixed(BODY_HEIGHT));
		body.surface(Sections.boxed(theme, "panel", "edge"));
		body.padding(Insets.of(4));
		body.gap(4);
		if (menu.mode() == Mode.ASSEMBLE) {
			assemble.build(theme, body);
		} else {
			workbench.build(theme, body);
		}
		frame.child(body);
		frame.child(inventory(theme));
	}

	private FlowLayout header(Theme theme) {
		FlowLayout header = Sections.fixedRow(BODY_WIDTH, HEADER_HEIGHT, 4);
		header.surface(Sections.boxed(theme, "header", "frame_edge"));
		header.padding(Insets.left(6));
		header.child(Sections.cell(theme, "banner_title", title, BODY_WIDTH - 2 * TAB_WIDTH - 16));
		for (Mode mode : Mode.values()) {
			ButtonComponent tab = Sections.button(
				Component.translatable("civilizations.gun_table." + mode.name().toLowerCase(Locale.ROOT)), TAB_WIDTH, 16,
				() -> press(mode.ordinal()));
			tab.active(menu.mode() != mode);
			header.child(tab);
		}
		return header;
	}

	private FlowLayout inventory(Theme theme) {
		FlowLayout grid = Sections.column(0);
		for (int row = 0; row < ROWS; row++) {
			FlowLayout line = Sections.row(0);
			for (int column = 0; column < COLUMNS; column++) {
				line.child(slot(theme, GunTableMenu.OWN_SLOTS + row * COLUMNS + column));
			}
			grid.child(line);
		}
		return grid;
	}

	FlowLayout slot(Theme theme, int index) {
		FlowLayout box = box(theme);
		box.child(slotAsComponent(index));
		return box;
	}

	static FlowLayout box(Theme theme, UIComponent... children) {
		FlowLayout box = UIContainers.verticalFlow(Sizing.fixed(CELL), Sizing.fixed(CELL));
		box.surface(Sections.boxed(theme, "card", "edge"));
		box.padding(Insets.of(1));
		box.children(List.of(children));
		return box;
	}

	void press(int button) {
		menu.clickMenuButton(minecraft.player, button);
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
		refresh();
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return event.isEscape() || !workbench.takesKey(event) ? super.keyPressed(event) : true;
	}
}
