package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Shade;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.client.theme.TopicIcons;
import io.github.suhass3106.civilizations.ui.view.ResearchViews;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ActiveTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.EraBand;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ResearchPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicLink;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicState;
import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.util.UISounds;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TopicTreeComponent extends BaseUIComponent {
	private static final int COLUMN = 27;
	private static final int ROW = 28;
	private static final int NODE = 20;
	private static final int ICON = 16;
	private static final int TITLE = 14;
	private static final int BAR = 18;
	private static final int BAR_GAP = 6;
	private static final int LINE = 2;
	private static final int DASH = 3;
	public static final int WIDTH = ResearchViews.BRANCHES.size() * COLUMN;

	private record Box(int left, int top, int width, int height) {
		boolean contains(double px, double py) {
			return px >= left && px < left + width && py >= top && py < top + height;
		}

		int centreX() {
			return left + width / 2;
		}

		int centreY() {
			return top + height / 2;
		}
	}

	private record Node(TopicRow topic, Box box) {
	}

	private record Title(String era, int top, int bottom) {
	}

	private final Theme theme;
	private final TopicIcons icons;
	private final ResearchPart part;
	private final Supplier<String> selected;
	private final Consumer<String> onSelect;
	private final Map<String, Node> nodes = new LinkedHashMap<>();
	private final Map<String, Title> titles = new LinkedHashMap<>();
	private final int treeHeight;

	public TopicTreeComponent(Theme theme, TopicIcons icons, ResearchPart part, Supplier<String> selected,
			Consumer<String> onSelect) {
		this.theme = theme;
		this.icons = icons;
		this.part = part;
		this.selected = selected;
		this.onSelect = onSelect;
		int top = 0;
		for (EraBand band : part.bands()) {
			top = place(band, top);
		}
		treeHeight = top;
	}

	private int place(EraBand band, int top) {
		int first = top + TITLE;
		int rows = band.topics().stream().filter(t -> !t.fullBar()).mapToInt(TopicRow::row).max().orElse(0);
		int bottom = first + rows * ROW;
		for (TopicRow topic : band.topics()) {
			nodes.put(topic.id(), new Node(topic, topic.fullBar()
				? new Box(0, bottom, WIDTH, BAR)
				: new Box(topic.branch() * COLUMN + (COLUMN - NODE) / 2, first + (topic.row() - 1) * ROW + (ROW - NODE) / 2,
					NODE, NODE)));
		}
		titles.put(band.era(), new Title(band.era(), top, bottom));
		return bottom + (band.topics().stream().anyMatch(TopicRow::fullBar) ? BAR + BAR_GAP : 0);
	}

	@Override
	protected int determineHorizontalContentSize(Sizing sizing) {
		return WIDTH;
	}

	@Override
	protected int determineVerticalContentSize(Sizing sizing) {
		return treeHeight;
	}

	@Override
	public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		titles.values().forEach(title -> drawBand(graphics, title));
		nodes.values().forEach(node -> drawLinks(graphics, node));
		nodes.values().forEach(node -> drawNode(graphics, node, node.box().contains(mouseX - x, mouseY - y)));
	}

	private void drawBand(OwoUIGraphics graphics, Title title) {
		int trunk = Shade.mix(theme.colour("panel"), theme.colour("edge"), 0.35f);
		for (int branch = 0; branch < ResearchViews.BRANCHES.size(); branch++) {
			int centre = x + branch * COLUMN + COLUMN / 2;
			graphics.fill(centre, y + title.top() + TITLE, centre + 1, y + title.bottom(), trunk);
		}
		graphics.fill(x, y + title.top() + TITLE - 2, x + WIDTH, y + title.top() + TITLE - 1, theme.colour("edge"));
		graphics.drawText(Component.translatable("civilizations.era." + title.era()), x + 2, y + title.top() + 2, 1,
			theme.colour("head"));
	}

	private void drawLinks(OwoUIGraphics graphics, Node node) {
		for (TopicLink link : node.topic().links()) {
			Node from = nodes.get(link.from());
			if (from != null) {
				drawLink(graphics, from.box(), node.box(), theme.colour(link.finished() ? "topic_finished" : "topic_line"));
			}
		}
	}

	private void drawLink(OwoUIGraphics graphics, Box from, Box to, int colour) {
		int startX = x + from.centreX();
		int endX = x + to.centreX();
		int startY = y + from.centreY();
		int endY = y + to.centreY();
		graphics.fill(Math.min(startX, endX), startY, Math.max(startX, endX) + LINE, startY + LINE, colour);
		graphics.fill(endX, Math.min(startY, endY), endX + LINE, Math.max(startY, endY) + LINE, colour);
	}

	private void drawNode(OwoUIGraphics graphics, Node node, boolean hovered) {
		TopicRow topic = node.topic();
		Box box = node.box();
		int left = x + box.left();
		int top = y + box.top();
		int fill = theme.colour(topic.state() == TopicState.FINISHED ? "topic_finished" : "card");
		graphics.fill(left, top, left + box.width(), top + box.height(), hovered ? Shade.lighten(fill, 0.25f) : fill);
		if (topic.state() == TopicState.ACTIVE) {
			drawProgress(graphics, box);
		}
		if (topic.state() == TopicState.LOCKED) {
			drawDashes(graphics, left, top, box.width(), box.height(), theme.colour("topic_locked"));
		} else {
			graphics.drawRectOutline(left, top, box.width(), box.height(), theme.colour(edge(topic.state())));
		}
		if (topic.id().equals(selected.get())) {
			graphics.drawRectOutline(left - 1, top - 1, box.width() + 2, box.height() + 2, theme.colour("topic_selected"));
		}
		graphics.item(icons.of(topic.id()), left + 2, top + (box.height() - ICON) / 2);
		if (topic.fullBar()) {
			Font font = Minecraft.getInstance().font;
			graphics.drawText(name(topic.id()), left + (box.width() - font.width(name(topic.id()))) / 2,
				top + (box.height() - font.lineHeight) / 2 + 1, 1, theme.colour("ink"));
		}
	}

	private static String edge(TopicState state) {
		return switch (state) {
			case FINISHED -> "frame";
			case ACTIVE -> "positive";
			case QUEUED -> "topic_queued";
			case OPEN, LOCKED -> "ink";
		};
	}

	private void drawProgress(OwoUIGraphics graphics, Box box) {
		int percent = part.active().map(ActiveTopic::percent).orElse(0);
		int filled = box.width() * percent / 100;
		int left = x + box.left();
		int top = y + box.top();
		graphics.fill(left, top, left + filled, top + box.height(),
			Shade.mix(theme.colour("card"), theme.colour("positive"), 0.45f));
	}

	private static void drawDashes(OwoUIGraphics graphics, int left, int top, int width, int height, int colour) {
		for (int i = 0; i < width; i += 2 * DASH) {
			int end = Math.min(left + width, left + i + DASH);
			graphics.fill(left + i, top, end, top + 1, colour);
			graphics.fill(left + i, top + height - 1, end, top + height, colour);
		}
		for (int i = 0; i < height; i += 2 * DASH) {
			int end = Math.min(top + height, top + i + DASH);
			graphics.fill(left, top + i, left + 1, end, colour);
			graphics.fill(left + width - 1, top + i, left + width, end, colour);
		}
	}

	private Optional<TopicRow> topicAt(double px, double py) {
		return nodes.values().stream().filter(node -> node.box().contains(px, py)).map(Node::topic).findFirst();
	}

	@Override
	public boolean onMouseDown(MouseButtonEvent event, boolean doubled) {
		Optional<TopicRow> topic = topicAt(event.x(), event.y());
		topic.ifPresent(row -> {
			UISounds.playButtonSound();
			onSelect.accept(row.id());
		});
		return topic.isPresent() || super.onMouseDown(event, doubled);
	}

	@Override
	public boolean shouldDrawTooltip(double mouseX, double mouseY) {
		Optional<TopicRow> topic = isInBoundingBox(mouseX, mouseY) ? topicAt(mouseX - x, mouseY - y) : Optional.empty();
		topic.ifPresent(row -> tooltip(name(row.id())));
		return topic.isPresent();
	}

	public static Component name(String topicId) {
		return Component.translatable("civilizations.topic." + topicId);
	}
}
