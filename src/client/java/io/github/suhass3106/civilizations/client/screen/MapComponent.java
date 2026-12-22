package io.github.suhass3106.civilizations.client.screen;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.suhass3106.civilizations.client.map.MapCameraState;
import io.github.suhass3106.civilizations.client.map.MapSpriteRegistry;
import io.github.suhass3106.civilizations.client.map.MapTerrainBaker;
import io.github.suhass3106.civilizations.client.map.MapTerrainTexture;
import io.github.suhass3106.civilizations.client.map.TerritoryLayer;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.base.BaseUIComponent;
import io.wispforest.owo.ui.core.OwoUIGraphics;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.util.UISounds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public final class MapComponent extends BaseUIComponent {
	private static final int VIEW_MARGIN = 6;
	private static final double LINK_STEP_PX = 2.0;
	private static final int LINK_DOT = 2;
	private static final int MIN_VIEW_HALF = 12;
	private static final int MIN_BUILDING_PX = 14;
	private static final int CITIZEN_DRAW_SIZE = 8;
	private static final int CALLOUT_ICON_SIZE = 14;
	private static final int CALLOUT_ICON_BOX = 16;
	private static final int CALLOUT_PAD = 4;
	private static final int CALLOUT_TAIL_H = 4;
	private static final int CALLOUT_MARGIN = 4;
	private static final int COMPASS_SIZE = 14;
	private static final int CTRL_SIZE = 12;
	private static final int CTRL_GAP = 2;
	private static final int HUD_INSET = 4;

	private sealed interface SpriteEntry permits TreeEntry, BuildingEntry {
		int sortY();

		int layer();

		int sortX();
	}

	private record TreeEntry(
		int sortY,
		int sortX,
		int left,
		int top,
		int width,
		int height,
		int footX,
		int footY,
		boolean pine
	) implements SpriteEntry {
		@Override
		public int layer() {
			return 0;
		}
	}

	private record BuildingEntry(
		int sortY,
		int sortX,
		int layer,
		ViewPart.Outline outline,
		MapSpriteRegistry.Sprite sprite,
		int left,
		int top,
		int drawW,
		int drawH,
		int footLeft,
		int footTop,
		int footRight,
		int footBottom
	) implements SpriteEntry {
		boolean contains(int mx, int my) {
			boolean inSprite = mx >= left && mx < left + drawW && my >= top && my < top + drawH;
			boolean inFoot = mx >= footLeft && mx < footRight && my >= footTop && my < footBottom;
			return inSprite || inFoot;
		}

		int anchorX() {
			return left + drawW / 2;
		}
	}

	private record Projection(
		int rotation,
		double camX,
		double camZ,
		double centerX,
		double centerY,
		float pixelScale
	) {
		double screenX(double wx, double wz) {
			return centerX + MapCameraState.rotateX(rotation, wx - camX, wz - camZ) * pixelScale;
		}

		double screenY(double wx, double wz) {
			return centerY + MapCameraState.rotateZ(rotation, wx - camX, wz - camZ) * pixelScale;
		}
	}

	private ViewPart.MapPart map;
	private ViewPart.MarkersPart markers;
	private ViewPart.BuildPart build;
	private ViewPart.TerritoryPart territory;
	private List<ViewPart.LinkRow> links;
	private final Theme theme;
	private final MapTerrainTexture terrainTexture;
	private final MapCameraState camera;

	private BuildingEntry hoveredBuilding;

	public MapComponent(int side, ViewPart.MapPart map, ViewPart.MarkersPart markers, ViewPart.BuildPart build,
			Theme theme, MapTerrainTexture terrainTexture, MapCameraState camera) {
		this(side, map, markers, build, new ViewPart.TerritoryPart(0, 0, 0, new byte[0], List.of(), List.of()),
			List.of(), theme, terrainTexture, camera);
	}

	public MapComponent(int side, ViewPart.MapPart map, ViewPart.MarkersPart markers, ViewPart.BuildPart build,
			ViewPart.TerritoryPart territory, List<ViewPart.LinkRow> links, Theme theme,
			MapTerrainTexture terrainTexture, MapCameraState camera) {
		this.map = map;
		this.markers = markers;
		this.build = build;
		this.territory = territory;
		this.links = links;
		this.theme = theme;
		this.terrainTexture = terrainTexture;
		this.camera = camera;
		horizontalSizing(Sizing.fixed(side));
		verticalSizing(Sizing.fixed(side));
	}

	public void show(RealmView view) {
		map = view.map();
		markers = view.markers();
		build = view.build();
		territory = view.territory();
		links = view.resources().links();
	}

	@Override
	public boolean canFocus(UIComponent.FocusSource source) {
		return source == UIComponent.FocusSource.MOUSE_CLICK;
	}

	@Override
	public void drawFocusHighlight(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
	}

	@Override
	public boolean onMouseDown(MouseButtonEvent event, boolean doubled) {
		int lx = (int) Math.floor(event.x());
		int ly = (int) Math.floor(event.y());
		if (hitCompass(lx, ly)) {
			if (event.button() == 1) {
				camera.rotateCounterClockwise();
			} else {
				camera.rotateClockwise();
			}
			UISounds.playButtonSound();
			return true;
		}
		if (event.button() == 0) {
			if (hitZoomIn(lx, ly)) {
				camera.zoomIn();
				UISounds.playButtonSound();
				return true;
			}
			if (hitZoomOut(lx, ly)) {
				camera.zoomOut();
				UISounds.playButtonSound();
				return true;
			}
			if (hitReset(lx, ly)) {
				camera.reset();
				UISounds.playButtonSound();
				return true;
			}
			if (hitScale(lx, ly)) {
				camera.cycleScale();
				UISounds.playButtonSound();
				return true;
			}
			camera.setDragging(true);
			return true;
		}
		return super.onMouseDown(event, doubled);
	}

	@Override
	public boolean onMouseUp(MouseButtonEvent event) {
		if (event.button() == 0 && camera.dragging()) {
			camera.setDragging(false);
			return true;
		}
		return super.onMouseUp(event);
	}

	@Override
	public boolean onMouseDrag(MouseButtonEvent event, double dragX, double dragY) {
		if (camera.dragging() && event.button() == 0) {
			camera.panByScreenDelta(dragX, dragY, pixelScale(), maxPanRadius());
			return true;
		}
		return super.onMouseDrag(event, dragX, dragY);
	}

	@Override
	public boolean onMouseScroll(double mouseX, double mouseY, double amount) {
		camera.zoomByScroll(amount);
		camera.clampPan(maxPanRadius());
		return true;
	}

	@Override
	public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		int rot = camera.rotation();
		terrainTexture.ensure(map, rot);
		camera.clampPan(maxPanRadius());
		Projection proj = projection();

		graphics.fill(x, y, x + width, y + height, theme.colour("frame"));
		graphics.enableScissor(x, y, x + width, y + height);
		drawTerrain(graphics, proj);
		if (camera.scale() == MapCameraState.MapScale.LOCAL) {
			drawVignette(graphics);
			drawRing(graphics, proj);
			drawLinks(graphics, proj);
			List<SpriteEntry> entries = collectSprites(proj);
			hoveredBuilding = findHovered(entries, mouseX, mouseY);
			drawSprites(graphics, entries);
			drawCitizens(graphics, proj);
		} else {
			hoveredBuilding = null;
			TerritoryLayer.draw(graphics, Minecraft.getInstance().font, theme, x, y, width, height, territory,
				proj.rotation(), proj.camX(), proj.camZ(), proj.pixelScale());
		}
		graphics.disableScissor();
		drawBorder(graphics);
		drawCornerHud(graphics, mouseX - x, mouseY - y);
	}

	@Override
	public boolean shouldDrawTooltip(double mouseX, double mouseY) {
		int lx = (int) Math.floor(mouseX) - x;
		int ly = (int) Math.floor(mouseY) - y;
		return hoveredBuilding != null && isInBoundingBox(mouseX, mouseY) && !hitAnyHud(lx, ly);
	}

	@Override
	public void drawTooltip(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		if (!shouldDrawTooltip(mouseX, mouseY)) {
			return;
		}
		BuildingEntry target = hoveredBuilding;
		ViewPart.Outline outline = target.outline();
		Font font = Minecraft.getInstance().font;
		Component title = Sections.buildingName(outline.definitionId());
		Optional<ViewPart.JobRow> job = findJob(outline.id());
		Optional<ViewPart.BuildingRow> buildingRow = findBuilding(outline.id());
		Component status;
		String progressText = "";
		float progressRatio = 0f;
		if (outline.site()) {
			status = Component.translatable("civilizations.map.building");
			int next = job.map(ViewPart.JobRow::next).orElse(0);
			int total = job.map(ViewPart.JobRow::total).orElse(0);
			progressText = total > 0 ? next + "/" + total : "0%";
			progressRatio = total > 0 ? Math.clamp(next / (float) total, 0f, 1f) : 0f;
		} else {
			status = buildingRow
				.map(r -> (Component) Component.translatable("civilizations.map.level_active", r.level()))
				.orElse(Component.translatable("civilizations.map.active"));
		}

		int statusWidth = outline.site()
			? font.width(status) + font.width(progressText) + 8
			: font.width(status);
		int textWidth = Math.max(58, Math.max(font.width(title), statusWidth));
		int cardWidth = CALLOUT_PAD + CALLOUT_ICON_BOX + 4 + textWidth + CALLOUT_PAD;
		int cardHeight = outline.site() ? 31 : 25;
		int guiW = graphics.guiWidth();
		int guiH = graphics.guiHeight();
		int cardX = Math.clamp(target.anchorX() - cardWidth / 2, CALLOUT_MARGIN,
			Math.max(CALLOUT_MARGIN, guiW - cardWidth - CALLOUT_MARGIN));
		int aboveY = target.top() - cardHeight - CALLOUT_TAIL_H - 1;
		boolean tailDown = aboveY >= CALLOUT_MARGIN;
		int cardY = tailDown ? aboveY : target.top() + target.drawH() + CALLOUT_TAIL_H + 1;
		cardY = Math.clamp(cardY, CALLOUT_MARGIN, Math.max(CALLOUT_MARGIN, guiH - cardHeight - CALLOUT_MARGIN));
		int tailX = Math.clamp(target.anchorX(), cardX + 7, cardX + cardWidth - 7);

		graphics.nextStratum();
		drawCalloutFrame(graphics, cardX, cardY, cardWidth, cardHeight, tailX, tailDown);
		drawCalloutIcon(graphics, target.sprite(), cardX + CALLOUT_PAD,
			cardY + (cardHeight - CALLOUT_ICON_BOX) / 2);

		int textX = cardX + CALLOUT_PAD + CALLOUT_ICON_BOX + 4;
		graphics.text(font, title, textX, cardY + 4, theme.colour("banner_text"), true);
		int statusColor = theme.colour(outline.site() ? "accent" : "banner_text");
		graphics.text(font, status, textX, cardY + 14, statusColor, false);
		if (outline.site()) {
			int ratioX = cardX + cardWidth - CALLOUT_PAD - font.width(progressText);
			graphics.text(font, progressText, ratioX, cardY + 14, theme.colour("banner_text"), false);
			drawProgressBar(graphics, textX, cardY + 23, textWidth, progressRatio);
		}
	}

	private Projection projection() {
		return new Projection(
			camera.rotation(),
			markers.centre().x() + 0.5 + camera.panX(),
			markers.centre().z() + 0.5 + camera.panZ(),
			x + width * 0.5,
			y + height * 0.5,
			pixelScale());
	}

	private int baseHalf() {
		return Math.max(MIN_VIEW_HALF, markers.radius() + VIEW_MARGIN);
	}

	private float pixelScale() {
		if (camera.scale() != MapCameraState.MapScale.LOCAL) {
			return width / (float) (camera.scale().chunks() * 16);
		}
		float baseSpan = baseHalf() * 2 + 1;
		return (width / baseSpan) * camera.zoom();
	}

	private float maxPanRadius() {
		if (camera.scale() != MapCameraState.MapScale.LOCAL) {
			return Math.max(0f, (territory.size() - camera.scale().chunks()) * 8.0f);
		}
		int half = baseHalf();
		float worldExtent = Math.max(half, map.size() * 0.5f);
		return Math.max(0f, worldExtent - (half / camera.zoom()));
	}

	private void drawTerrain(OwoUIGraphics graphics, Projection proj) {
		GpuTextureView view = terrainTexture.textureView();
		GpuSampler sampler = terrainTexture.sampler();
		if (view == null || sampler == null || map.size() <= 0) {
			return;
		}
		double wx0 = map.minX();
		double wz0 = map.minZ();
		double wx1 = map.minX() + map.size();
		double wz1 = map.minZ() + map.size();
		double sxA = proj.screenX(wx0, wz0);
		double syA = proj.screenY(wx0, wz0);
		double sxB = proj.screenX(wx1, wz1);
		double syB = proj.screenY(wx1, wz1);
		double mapLeft = Math.min(sxA, sxB);
		double mapRight = Math.max(sxA, sxB);
		double mapTop = Math.min(syA, syB);
		double mapBottom = Math.max(syA, syB);
		double spanX = mapRight - mapLeft;
		double spanY = mapBottom - mapTop;
		if (spanX <= 0.0 || spanY <= 0.0) {
			return;
		}
		int drawX0 = (int) Math.max(x, Math.floor(mapLeft));
		int drawY0 = (int) Math.max(y, Math.floor(mapTop));
		int drawX1 = (int) Math.min(x + width, Math.ceil(mapRight));
		int drawY1 = (int) Math.min(y + height, Math.ceil(mapBottom));
		if (drawX1 <= drawX0 || drawY1 <= drawY0) {
			return;
		}
		float u0 = (float) ((drawX0 - mapLeft) / spanX);
		float u1 = (float) ((drawX1 - mapLeft) / spanX);
		float v0 = (float) ((drawY0 - mapTop) / spanY);
		float v1 = (float) ((drawY1 - mapTop) / spanY);
		graphics.blit(view, sampler, drawX0, drawY0, drawX1, drawY1, u0, u1, v0, v1);
	}

	private void drawVignette(OwoUIGraphics graphics) {
		int base = theme.colour("header");
		int[] alphas = {84, 48, 22, 10};
		for (int i = 0; i < alphas.length; i++) {
			int col = ARGB.color(alphas[i], base);
			graphics.drawRectOutline(x + i, y + i, width - i * 2, height - i * 2, col);
		}
	}

	private void drawBorder(OwoUIGraphics graphics) {
		graphics.drawRectOutline(x, y, width, height, theme.colour("edge"));
		graphics.drawRectOutline(x + 1, y + 1, width - 2, height - 2, theme.colour("frame"));
	}

	private void drawRing(OwoUIGraphics graphics, Projection proj) {
		double centreX = proj.screenX(markers.centre().x() + 0.5, markers.centre().z() + 0.5);
		double centreZ = proj.screenY(markers.centre().x() + 0.5, markers.centre().z() + 0.5);
		double radiusPx = markers.radius() * proj.pixelScale();
		if (radiusPx < 2.0) {
			return;
		}
		double circumference = Math.TAU * radiusPx;
		int dashCount = Math.clamp(Math.round(circumference / 8.0), 16, 120);
		double period = Math.TAU / dashCount;
		double dashSpan = period * 0.52;
		int subSteps = 4;
		int shadow = ARGB.color(180, theme.colour("map_ring_shadow"));
		int cream = theme.colour("map_ring");
		drawRingPass(graphics, centreX, centreZ, radiusPx, dashCount, period, dashSpan, subSteps, 1, 1, shadow);
		drawRingPass(graphics, centreX, centreZ, radiusPx, dashCount, period, dashSpan, subSteps, 0, 0, cream);
	}

	private static void drawRingPass(OwoUIGraphics graphics, double centreX, double centreZ, double radiusPx,
			int dashCount, double period, double dashSpan, int subSteps, int ox, int oz, int colour) {
		for (int i = 0; i < dashCount; i++) {
			double start = i * period;
			for (int s = 0; s < subSteps; s++) {
				double angle = start + dashSpan * (s / (double) (subSteps - 1));
				int px = (int) Math.round(centreX + Math.cos(angle) * radiusPx) + ox;
				int pz = (int) Math.round(centreZ + Math.sin(angle) * radiusPx) + oz;
				graphics.fill(px, pz, px + 2, pz + 2, colour);
			}
		}
	}

	private List<SpriteEntry> collectSprites(Projection proj) {
		List<SpriteEntry> entries = new ArrayList<>();
		MapSpriteRegistry.Sprite treeSample = MapSpriteRegistry.tree(false);
		int treeW = Math.clamp(Math.round(proj.pixelScale() * 7.5f), 8, 22);
		int treeH = Math.round(treeW * (treeSample.height() / (float) treeSample.width()));
		for (MapTerrainBaker.TreeAnchor tree : terrainTexture.trees()) {
			if (nearAnyBuilding(tree.worldX(), tree.worldZ())) {
				continue;
			}
			int footX = (int) Math.round(proj.screenX(tree.worldX() + 0.5, tree.worldZ() + 0.85));
			int footY = (int) Math.round(proj.screenY(tree.worldX() + 0.5, tree.worldZ() + 0.85));
			entries.add(new TreeEntry(footY, footX, footX - treeW / 2, footY - treeH,
				treeW, treeH, footX, footY, tree.pine()));
		}
		for (ViewPart.Outline outline : markers.buildings()) {
			double xA = proj.screenX(outline.minX(), outline.minZ());
			double yA = proj.screenY(outline.minX(), outline.minZ());
			double xB = proj.screenX(outline.maxX() + 1, outline.maxZ() + 1);
			double yB = proj.screenY(outline.maxX() + 1, outline.maxZ() + 1);
			int footLeft = (int) Math.round(Math.min(xA, xB));
			int footTop = (int) Math.round(Math.min(yA, yB));
			int footRight = (int) Math.round(Math.max(xA, xB));
			int footBottom = (int) Math.round(Math.max(yA, yB));
			int footW = Math.max(4, footRight - footLeft);
			int footH = Math.max(4, footBottom - footTop);
			MapSpriteRegistry.Sprite sprite = MapSpriteRegistry.building(outline.definitionId(), proj.rotation());
			int drawW = Math.max(MIN_BUILDING_PX, Math.round(Math.max(footW, footH) * 1.15f));
			int drawH = Math.round(drawW * (sprite.height() / (float) sprite.width()));
			int spriteLeft = (footLeft + footRight - drawW) / 2;
			int spriteTop = footBottom - drawH + 1;
			entries.add(new BuildingEntry(footBottom, footLeft, outline.site() ? 2 : 1,
				outline, sprite, spriteLeft, spriteTop, drawW, drawH, footLeft, footTop, footRight, footBottom));
		}
		entries.sort(Comparator.comparingInt(SpriteEntry::sortY)
			.thenComparingInt(SpriteEntry::layer)
			.thenComparingInt(SpriteEntry::sortX));
		return entries;
	}

	private boolean nearAnyBuilding(int wx, int wz) {
		for (ViewPart.Outline outline : markers.buildings()) {
			if (wx >= outline.minX() - 1 && wx <= outline.maxX() + 1
				&& wz >= outline.minZ() - 1 && wz <= outline.maxZ() + 1) {
				return true;
			}
		}
		return false;
	}

	private BuildingEntry findHovered(List<SpriteEntry> entries, int mouseX, int mouseY) {
		int lx = mouseX - x;
		int ly = mouseY - y;
		if (!isInBoundingBox(mouseX, mouseY) || hitAnyHud(lx, ly)) {
			return null;
		}
		for (int i = entries.size() - 1; i >= 0; i--) {
			if (entries.get(i) instanceof BuildingEntry building && building.contains(mouseX, mouseY)) {
				return building;
			}
		}
		return null;
	}

	private void drawLinks(OwoUIGraphics graphics, Projection proj) {
		for (ViewPart.LinkRow link : links) {
			drawLine(graphics, proj, link.fromAt(), link.toAt(), theme.colour(linkToken(link.state())));
		}
	}

	private static String linkToken(LinkState state) {
		return switch (state) {
			case WORKING -> "positive";
			case BROKEN -> "negative";
			case NO_ROUTE -> "ink_muted";
		};
	}

	private static void drawLine(OwoUIGraphics graphics, Projection proj, Pos from, Pos to, int colour) {
		double x0 = proj.screenX(from.x() + 0.5, from.z() + 0.5);
		double y0 = proj.screenY(from.x() + 0.5, from.z() + 0.5);
		double x1 = proj.screenX(to.x() + 0.5, to.z() + 0.5);
		double y1 = proj.screenY(to.x() + 0.5, to.z() + 0.5);
		int steps = Math.max(1, (int) (Math.hypot(x1 - x0, y1 - y0) / LINK_STEP_PX));
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			int px = (int) Math.round(x0 + (x1 - x0) * t);
			int py = (int) Math.round(y0 + (y1 - y0) * t);
			graphics.fill(px, py, px + LINK_DOT, py + LINK_DOT, colour);
		}
	}

	private void drawSprites(OwoUIGraphics graphics, List<SpriteEntry> entries) {
		int shadowColor = ARGB.color(88, theme.colour("header"));
		int highlight = theme.colour("map_highlight");
		for (SpriteEntry entry : entries) {
			switch (entry) {
				case TreeEntry tree -> {
					MapSpriteRegistry.Sprite sprite = MapSpriteRegistry.tree(tree.pine());
					int shadowW = Math.max(4, tree.width() / 2);
					graphics.fill(tree.footX() - shadowW / 2, tree.footY() - 2,
						tree.footX() + shadowW / 2, tree.footY() + 1, shadowColor);
					graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.texture(), tree.left(), tree.top(),
						0, 0, tree.width(), tree.height(), sprite.width(), sprite.height(),
						sprite.width(), sprite.height(), -1);
				}
				case BuildingEntry b -> {
					MapSpriteRegistry.Sprite sprite = b.sprite();
					graphics.fill(b.footLeft() - 1, b.footTop() + 1, b.footRight() + 1, b.footBottom() + 2,
						shadowColor);
					if (b == hoveredBuilding && sprite.maskTexture() != null) {
						drawSilhouetteOutline(graphics, b, sprite, highlight);
					}
					int tint = b.outline().site() ? ARGB.white(0.72f) : -1;
					graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.texture(), b.left(), b.top(),
						0, 0, b.drawW(), b.drawH(), sprite.width(), sprite.height(),
						sprite.width(), sprite.height(), tint);
					if (b.outline().site()) {
						MapSpriteRegistry.Sprite overlay = MapSpriteRegistry.constructionOverlay();
						graphics.blit(RenderPipelines.GUI_TEXTURED, overlay.texture(), b.left(), b.top(),
							0, 0, b.drawW(), b.drawH(), overlay.width(), overlay.height(),
							overlay.width(), overlay.height(), -1);
					}
				}
			}
		}
	}

	private static void drawSilhouetteOutline(OwoUIGraphics graphics, BuildingEntry b,
			MapSpriteRegistry.Sprite sprite, int highlight) {
		int[] ox = {-1, 1, 0, 0};
		int[] oy = {0, 0, -1, 1};
		for (int i = 0; i < 4; i++) {
			graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.maskTexture(),
				b.left() + ox[i], b.top() + oy[i], 0, 0, b.drawW(), b.drawH(),
				sprite.width(), sprite.height(), sprite.width(), sprite.height(), highlight);
		}
	}

	private void drawCitizens(OwoUIGraphics graphics, Projection proj) {
		int shadow = ARGB.color(110, theme.colour("header"));
		List<ViewPart.Marker> sorted = new ArrayList<>(markers.citizens());
		sorted.sort(Comparator.comparingDouble(m -> proj.screenY(m.x() + 0.5, m.z() + 0.5)));
		for (ViewPart.Marker marker : sorted) {
			int cx = (int) Math.round(proj.screenX(marker.x() + 0.5, marker.z() + 0.5));
			int cz = (int) Math.round(proj.screenY(marker.x() + 0.5, marker.z() + 0.5));
			MapSpriteRegistry.Sprite sprite = MapSpriteRegistry.citizen(marker.job());
			graphics.fill(cx - 2, cz, cx + 2, cz + 2, shadow);
			graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.texture(),
				cx - CITIZEN_DRAW_SIZE / 2, cz - CITIZEN_DRAW_SIZE + 2,
				0, 0, CITIZEN_DRAW_SIZE, CITIZEN_DRAW_SIZE,
				sprite.width(), sprite.height(), sprite.width(), sprite.height(), -1);
		}
	}

	private void drawCornerHud(OwoUIGraphics graphics, int lx, int ly) {
		Font font = Minecraft.getInstance().font;
		int cx = compassX();
		int cy = compassY();
		boolean compassHover = hitCompass(lx, ly);
		drawHudBox(graphics, x + cx, y + cy, COMPASS_SIZE, COMPASS_SIZE, compassHover);
		String dir = camera.compassLabel();
		int textCol = theme.colour(camera.rotation() == 0 ? "banner_text" : "banner_title");
		graphics.text(font, dir, x + cx + (COMPASS_SIZE - font.width(dir)) / 2 + 1, y + cy + 3, textCol, true);

		int bx = zoomInX();
		int by = ctrlY();
		drawHudBox(graphics, x + bx, y + by, CTRL_SIZE, CTRL_SIZE, hitZoomIn(lx, ly));
		drawPlusGlyph(graphics, x + bx, y + by, theme.colour("banner_text"));

		int mx = zoomOutX();
		drawHudBox(graphics, x + mx, y + by, CTRL_SIZE, CTRL_SIZE, hitZoomOut(lx, ly));
		drawMinusGlyph(graphics, x + mx, y + by, theme.colour("banner_text"));

		int rx = resetX();
		drawHudBox(graphics, x + rx, y + by, CTRL_SIZE, CTRL_SIZE, hitReset(lx, ly));
		drawResetGlyph(graphics, x + rx, y + by, theme.colour("banner_text"));

		int sx = scaleX();
		int sw = scaleWidth();
		drawHudBox(graphics, x + sx, y + by, sw, CTRL_SIZE, hitScale(lx, ly));
		String scaleLabel = switch (camera.scale()) {
			case LOCAL -> "L";
			case CHUNKS_64 -> "64";
			case CHUNKS_128 -> "128";
		};
		graphics.text(font, scaleLabel, x + sx + (sw - font.width(scaleLabel)) / 2, y + by + 2,
			theme.colour("banner_text"), true);
	}

	private void drawHudBox(OwoUIGraphics graphics, int bx, int by, int bw, int bh, boolean hovered) {
		int drop = ARGB.color(140, theme.colour("callout_shadow"));
		int bg = theme.colour(hovered ? "tab_hover" : "callout_bg");
		int edge = theme.colour(hovered ? "banner_title" : "callout_edge");
		graphics.fill(bx + 1, by + 1, bx + bw + 1, by + bh + 1, drop);
		graphics.fill(bx, by, bx + bw, by + bh, bg);
		graphics.drawRectOutline(bx, by, bw, bh, theme.colour("callout_shadow"));
		graphics.drawRectOutline(bx + 1, by + 1, bw - 2, bh - 2, edge);
	}

	private static void drawPlusGlyph(OwoUIGraphics graphics, int bx, int by, int color) {
		graphics.fill(bx + 3, by + 5, bx + 9, by + 7, color);
		graphics.fill(bx + 5, by + 3, bx + 7, by + 9, color);
	}

	private static void drawMinusGlyph(OwoUIGraphics graphics, int bx, int by, int color) {
		graphics.fill(bx + 3, by + 5, bx + 9, by + 7, color);
	}

	private static void drawResetGlyph(OwoUIGraphics graphics, int bx, int by, int color) {
		graphics.drawRectOutline(bx + 3, by + 3, 6, 6, color);
		graphics.fill(bx + 5, by + 5, bx + 7, by + 7, color);
	}

	private int compassX() {
		return width - HUD_INSET - COMPASS_SIZE;
	}

	private int compassY() {
		return HUD_INSET;
	}

	private int ctrlY() {
		return height - HUD_INSET - CTRL_SIZE;
	}

	private int resetX() {
		return width - HUD_INSET - CTRL_SIZE;
	}

	private int zoomOutX() {
		return resetX() - CTRL_GAP - CTRL_SIZE;
	}

	private int zoomInX() {
		return zoomOutX() - CTRL_GAP - CTRL_SIZE;
	}

	private int scaleWidth() {
		return 20;
	}

	private int scaleX() {
		return zoomInX() - CTRL_GAP - scaleWidth();
	}

	private boolean hitCompass(int lx, int ly) {
		return insideRect(lx, ly, compassX(), compassY(), COMPASS_SIZE, COMPASS_SIZE);
	}

	private boolean hitZoomIn(int lx, int ly) {
		return insideRect(lx, ly, zoomInX(), ctrlY(), CTRL_SIZE, CTRL_SIZE);
	}

	private boolean hitZoomOut(int lx, int ly) {
		return insideRect(lx, ly, zoomOutX(), ctrlY(), CTRL_SIZE, CTRL_SIZE);
	}

	private boolean hitReset(int lx, int ly) {
		return insideRect(lx, ly, resetX(), ctrlY(), CTRL_SIZE, CTRL_SIZE);
	}

	private boolean hitScale(int lx, int ly) {
		return insideRect(lx, ly, scaleX(), ctrlY(), scaleWidth(), CTRL_SIZE);
	}

	private boolean hitAnyHud(int lx, int ly) {
		return hitCompass(lx, ly) || hitZoomIn(lx, ly) || hitZoomOut(lx, ly) || hitReset(lx, ly) || hitScale(lx, ly);
	}

	private static boolean insideRect(int lx, int ly, int rx, int ry, int rw, int rh) {
		return lx >= rx && lx < rx + rw && ly >= ry && ly < ry + rh;
	}

	private void drawCalloutFrame(OwoUIGraphics graphics, int cardX, int cardY, int cardW, int cardH,
			int tailX, boolean tailDown) {
		int drop = ARGB.color(140, theme.colour("callout_shadow"));
		int bg = theme.colour("callout_bg");
		int shadow = theme.colour("callout_shadow");
		int edge = theme.colour("callout_edge");
		graphics.fill(cardX + 2, cardY + 2, cardX + cardW + 2, cardY + cardH + 2, drop);
		graphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, bg);
		graphics.drawRectOutline(cardX, cardY, cardW, cardH, shadow);
		graphics.drawRectOutline(cardX + 1, cardY + 1, cardW - 2, cardH - 2, edge);
		for (int i = 0; i < CALLOUT_TAIL_H; i++) {
			int halfW = CALLOUT_TAIL_H - 1 - i;
			int ty = tailDown ? cardY + cardH - 1 + i : cardY - i;
			int left = tailX - halfW;
			int right = tailX + halfW + 1;
			graphics.fill(left - 1, ty, right + 1, ty + 1, shadow);
			if (halfW > 0) {
				graphics.fill(left, ty, right, ty + 1, i == 0 ? bg : edge);
				if (halfW > 1) {
					graphics.fill(left + 1, ty, right - 1, ty + 1, bg);
				}
			} else {
				graphics.fill(left, ty, right, ty + 1, edge);
			}
		}
	}

	private void drawCalloutIcon(OwoUIGraphics graphics, MapSpriteRegistry.Sprite sprite, int iconX, int iconY) {
		graphics.fill(iconX, iconY, iconX + CALLOUT_ICON_BOX, iconY + CALLOUT_ICON_BOX,
			theme.colour("callout_track"));
		graphics.drawRectOutline(iconX, iconY, CALLOUT_ICON_BOX, CALLOUT_ICON_BOX, theme.colour("callout_edge"));
		int offset = (CALLOUT_ICON_BOX - CALLOUT_ICON_SIZE) / 2;
		graphics.blit(RenderPipelines.GUI_TEXTURED, sprite.texture(), iconX + offset, iconY + offset,
			0, 0, CALLOUT_ICON_SIZE, CALLOUT_ICON_SIZE,
			sprite.width(), sprite.height(), sprite.width(), sprite.height(), -1);
	}

	private void drawProgressBar(OwoUIGraphics graphics, int barX, int barY, int barW, float ratio) {
		graphics.fill(barX, barY, barX + barW, barY + 4, theme.colour("callout_track"));
		graphics.drawRectOutline(barX, barY, barW, 4, theme.colour("callout_shadow"));
		int innerW = Math.max(0, barW - 2);
		int fillW = Math.round(innerW * ratio);
		if (fillW > 0) {
			graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 3, theme.colour("callout_gold"));
			graphics.fill(barX + 1, barY + 1, barX + 1 + fillW, barY + 2, theme.colour("callout_gold_hi"));
		}
	}

	private Optional<ViewPart.JobRow> findJob(int id) {
		return build.jobs().stream().filter(j -> j.id() == id).findFirst();
	}

	private Optional<ViewPart.BuildingRow> findBuilding(int id) {
		return build.buildings().stream().filter(b -> b.id() == id).findFirst();
	}
}
