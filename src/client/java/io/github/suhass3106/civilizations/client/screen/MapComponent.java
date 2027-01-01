package io.github.suhass3106.civilizations.client.screen;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import io.github.suhass3106.civilizations.client.map.FogTexture;
import io.github.suhass3106.civilizations.client.map.ForecastBaker.Detail;
import io.github.suhass3106.civilizations.client.map.ForecastTextures;
import io.github.suhass3106.civilizations.client.map.MapCameraState;
import io.github.suhass3106.civilizations.client.map.MapProjection;
import io.github.suhass3106.civilizations.client.map.MapProjection.Box;
import io.github.suhass3106.civilizations.client.map.MapSpriteRegistry;
import io.github.suhass3106.civilizations.client.map.MapTerrainBaker;
import io.github.suhass3106.civilizations.client.map.MapTerrainTexture;
import io.github.suhass3106.civilizations.client.map.PlayerMarker;
import io.github.suhass3106.civilizations.client.map.RadarLayer;
import io.github.suhass3106.civilizations.client.map.SettlementLayer;
import io.github.suhass3106.civilizations.client.map.TerritoryLayer;
import io.github.suhass3106.civilizations.client.realm.ClientRealm;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.ui.view.ForecastTile;
import io.github.suhass3106.civilizations.ui.view.MapWindow;
import io.github.suhass3106.civilizations.ui.view.MapWindow.TileKey;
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
import java.util.function.Consumer;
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
	private static final int WIRE_HEIGHT = 5;
	private static final int POLE_STEP_PX = 14;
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
	private static final int TARGET_SIZE = 3;
	private static final double CLICK_SLACK = 2;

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
		Optional<String> settlement,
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

	private ViewPart.MapPart map;
	private ViewPart.MarkersPart markers;
	private ViewPart.BuildPart build;
	private ViewPart.TerritoryPart territory;
	private ViewPart.SettlementsPart settlements;
	private ViewPart.SightPart sight;
	private ViewPart.RadarPart radar;
	private List<ViewPart.SettlementShape> otherSettlements;
	private List<ViewPart.LinkRow> links;
	private List<ViewPart.DealRow> deals;
	private final Theme theme;
	private final MapTerrainTexture terrainTexture;
	private final ForecastTextures forecastTextures;
	private final FogTexture fogTexture;
	private final MapCameraState camera;

	private BuildingEntry hoveredBuilding;
	private ViewPart.SettlementShape hoveredSettlement;
	private Consumer<Pos> onPick;
	private Pos target;
	private double pressedX;
	private double pressedY;
	private double dragged;

	public MapComponent(int side, RealmView view, Theme theme, MapTerrainTexture terrainTexture,
			ForecastTextures forecastTextures, FogTexture fogTexture, MapCameraState camera) {
		this.fogTexture = fogTexture;
		this.theme = theme;
		this.terrainTexture = terrainTexture;
		this.forecastTextures = forecastTextures;
		this.camera = camera;
		show(view);
		horizontalSizing(Sizing.fixed(side));
		verticalSizing(Sizing.fixed(side));
	}

	public void show(RealmView view) {
		map = view.map();
		markers = view.markers();
		build = view.build();
		territory = view.territory();
		settlements = view.settlements();
		sight = view.sight();
		radar = view.radar();
		otherSettlements = settlements.rows().stream()
			.filter(row -> row.x() != markers.centre().x() || row.z() != markers.centre().z()).toList();
		links = view.resources().links();
		deals = view.lines().deals();
		camera.follow(markers.centre(), settlements.reach());
	}

	public void pickTarget(Optional<Pos> chosen, Consumer<Pos> onPick) {
		target = chosen.orElse(null);
		this.onPick = onPick;
	}

	private void pick() {
		MapProjection proj = projection();
		target = new Pos((int) Math.floor(proj.worldX(x + pressedX, y + pressedY)), 0,
			(int) Math.floor(proj.worldZ(x + pressedX, y + pressedY)));
		UISounds.playButtonSound();
		onPick.accept(target);
	}

	private void drawTarget(OwoUIGraphics graphics, MapProjection proj) {
		if (target == null) {
			return;
		}
		int px = (int) Math.round(proj.screenX(target.x() + 0.5, target.z() + 0.5));
		int py = (int) Math.round(proj.screenY(target.x() + 0.5, target.z() + 0.5));
		int shadow = theme.colour("callout_shadow");
		int colour = theme.colour("negative");
		graphics.drawRectOutline(px - TARGET_SIZE, py - TARGET_SIZE, 2 * TARGET_SIZE + 1, 2 * TARGET_SIZE + 1, shadow);
		graphics.drawRectOutline(px - TARGET_SIZE + 1, py - TARGET_SIZE + 1, 2 * TARGET_SIZE - 1, 2 * TARGET_SIZE - 1,
			colour);
		graphics.fill(px, py - TARGET_SIZE - 2, px + 1, py + TARGET_SIZE + 3, colour);
		graphics.fill(px - TARGET_SIZE - 2, py, px + TARGET_SIZE + 3, py + 1, colour);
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
			pressedX = event.x();
			pressedY = event.y();
			dragged = 0;
			return true;
		}
		return super.onMouseDown(event, doubled);
	}

	@Override
	public boolean onMouseUp(MouseButtonEvent event) {
		if (event.button() == 0 && camera.dragging()) {
			camera.setDragging(false);
			if (onPick != null && dragged <= CLICK_SLACK) {
				pick();
			}
			return true;
		}
		return super.onMouseUp(event);
	}

	@Override
	public boolean onMouseDrag(MouseButtonEvent event, double dragX, double dragY) {
		if (camera.dragging() && event.button() == 0) {
			dragged += Math.abs(dragX) + Math.abs(dragY);
			camera.panByScreenDelta(dragX, dragY, pixelScale());
			return true;
		}
		return super.onMouseDrag(event, dragX, dragY);
	}

	@Override
	public boolean onMouseScroll(double mouseX, double mouseY, double amount) {
		camera.zoomByScroll(amount);
		return true;
	}

	@Override
	public void draw(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		int rot = camera.rotation();
		terrainTexture.ensure(map, rot);
		MapProjection proj = projection();
		requestTerrain(proj);
		boolean local = camera.scale() == MapCameraState.MapScale.LOCAL;
		Font font = Minecraft.getInstance().font;

		graphics.fill(x, y, x + width, y + height, theme.colour("map_unexplored"));
		graphics.enableScissor(x, y, x + width, y + height);
		drawForecast(graphics, proj, local ? Detail.NEAR : Detail.FAR);
		drawTerrain(graphics, proj);
		if (local) {
			hoveredSettlement = null;
			drawVignette(graphics);
			drawRing(graphics, proj);
			drawLinks(graphics, proj);
			drawProposals(graphics, proj);
			List<SpriteEntry> entries = collectSprites(proj);
			hoveredBuilding = findHovered(entries, mouseX, mouseY);
			drawSprites(graphics, entries);
			drawCitizens(graphics, proj);
			drawFog(graphics, proj);
			SettlementLayer.drawNames(graphics, font, theme, frame(), otherSettlements, proj);
		} else {
			hoveredBuilding = null;
			hoveredSettlement = isInBoundingBox(mouseX, mouseY)
				? SettlementLayer.pinAt(mouseX, mouseY, frame(), settlements.rows(), proj).orElse(null) : null;
			TerritoryLayer.draw(graphics, theme, x, y, width, height, territory,
				proj.rotation(), proj.camX(), proj.camZ(), proj.pixelScale());
			drawFog(graphics, proj);
			SettlementLayer.drawPins(graphics, font, theme, frame(), settlements.rows(), proj);
		}
		RadarLayer.draw(graphics, theme, frame(), radar, proj);
		PlayerMarker.draw(graphics, theme, frame(), proj, Minecraft.getInstance().player);
		drawTarget(graphics, proj);
		graphics.disableScissor();
		drawBorder(graphics);
		drawCornerHud(graphics, mouseX - x, mouseY - y);
	}

	@Override
	public boolean shouldDrawTooltip(double mouseX, double mouseY) {
		int lx = (int) Math.floor(mouseX) - x;
		int ly = (int) Math.floor(mouseY) - y;
		return (hoveredBuilding != null || hoveredSettlement != null) && isInBoundingBox(mouseX, mouseY)
			&& !hitAnyHud(lx, ly);
	}

	private void drawFog(OwoUIGraphics graphics, MapProjection proj) {
		fogTexture.draw(graphics, theme, frame(), sight, proj);
	}

	private Box frame() {
		return new Box(x, y, x + width, y + height);
	}

	private void requestTerrain(MapProjection proj) {
		int chunkX = (int) Math.floor(proj.camX()) >> 4;
		int chunkZ = (int) Math.floor(proj.camZ()) >> 4;
		if (camera.enters(MapWindow.around(chunkX, chunkZ))) {
			ClientRealm.get().focusMap(chunkX, chunkZ);
		}
	}

	private record Canopy(Box box, ForecastTextures.Layer layer) {
	}

	private void drawForecast(OwoUIGraphics graphics, MapProjection proj, Detail detail) {
		forecastTextures.beginFrame(detail);
		double halfBlocks = width * 0.5 / proj.pixelScale() + ForecastTextures.CANOPY_MARGIN;
		List<Canopy> canopies = new ArrayList<>();
		for (int tileX = tileAt(proj.camX() - halfBlocks); tileX <= tileAt(proj.camX() + halfBlocks); tileX++) {
			for (int tileZ = tileAt(proj.camZ() - halfBlocks); tileZ <= tileAt(proj.camZ() + halfBlocks); tileZ++) {
				ClientRealm.get().terrain().at(new TileKey(tileX, tileZ)).ifPresent(tile ->
					forecastTextures.get(tile, settlements, detail, proj.rotation()).ifPresent(drawn -> {
						drawLayer(graphics, drawn.ground(), tileBox(proj, tile, 0));
						drawn.canopy().ifPresent(layer -> canopies.add(
							new Canopy(tileBox(proj, tile, ForecastTextures.CANOPY_MARGIN), layer)));
					}));
			}
		}
		canopies.sort(Comparator.comparingInt(canopy -> canopy.box().top()));
		canopies.forEach(canopy -> drawLayer(graphics, canopy.layer(), canopy.box()));
	}

	private static Box tileBox(MapProjection proj, ForecastTile tile, int margin) {
		return proj.box(tile.minX() - margin, tile.minZ() - margin, tile.minX() + ForecastTile.BLOCKS + margin,
			tile.minZ() + ForecastTile.BLOCKS + margin);
	}

	private static void drawLayer(OwoUIGraphics graphics, ForecastTextures.Layer layer, Box box) {
		graphics.blit(layer.view(), layer.sampler(), box.left(), box.top(), box.right(), box.bottom(),
			0f, 1f, 0f, 1f);
	}

	private static int tileAt(double block) {
		return ForecastTile.tileAt((int) Math.floor(block));
	}

	private void drawSettlementTooltip(OwoUIGraphics graphics, ViewPart.SettlementShape settlement, int mouseX,
			int mouseY) {
		Font font = Minecraft.getInstance().font;
		Component rank = settlement.kingdom().isEmpty()
			? Component.translatable("civilizations.map.independent")
			: Component.translatable(settlement.capital() ? "civilizations.map.capital_of" : "civilizations.map.part_of",
				settlement.kingdom());
		int cardWidth = Math.max(font.width(settlement.name()), font.width(rank)) + 2 * CALLOUT_PAD + 2;
		int cardHeight = 25;
		int cardX = Math.clamp(mouseX - cardWidth / 2, CALLOUT_MARGIN,
			Math.max(CALLOUT_MARGIN, graphics.guiWidth() - cardWidth - CALLOUT_MARGIN));
		int cardY = Math.max(CALLOUT_MARGIN, mouseY - cardHeight - CALLOUT_TAIL_H - 5);
		graphics.nextStratum();
		drawCalloutFrame(graphics, cardX, cardY, cardWidth, cardHeight,
			Math.clamp(mouseX, cardX + 7, cardX + cardWidth - 7), true);
		graphics.text(font, settlement.name(), cardX + CALLOUT_PAD + 1, cardY + 4, theme.colour("banner_title"), true);
		graphics.text(font, rank, cardX + CALLOUT_PAD + 1, cardY + 14, theme.colour("banner_text"), false);
	}

	@Override
	public void drawTooltip(OwoUIGraphics graphics, int mouseX, int mouseY, float partialTicks, float delta) {
		if (!shouldDrawTooltip(mouseX, mouseY)) {
			return;
		}
		if (hoveredBuilding == null) {
			drawSettlementTooltip(graphics, hoveredSettlement, mouseX, mouseY);
			return;
		}
		BuildingEntry target = hoveredBuilding;
		ViewPart.Outline outline = target.outline();
		Font font = Minecraft.getInstance().font;
		Component title = Sections.buildingName(outline.definitionId());
		boolean own = target.settlement().isEmpty();
		boolean ownSite = own && outline.site();
		Optional<ViewPart.JobRow> job = findJob(outline.id());
		Optional<ViewPart.BuildingRow> buildingRow = findBuilding(outline.id());
		Component status;
		String progressText = "";
		float progressRatio = 0f;
		if (!own) {
			status = Component.literal(target.settlement().get());
		} else if (outline.site()) {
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

		int statusWidth = ownSite
			? font.width(status) + font.width(progressText) + 8
			: font.width(status);
		int textWidth = Math.max(58, Math.max(font.width(title), statusWidth));
		int cardWidth = CALLOUT_PAD + CALLOUT_ICON_BOX + 4 + textWidth + CALLOUT_PAD;
		int cardHeight = ownSite ? 31 : 25;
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
		int statusColor = theme.colour(ownSite ? "accent" : "banner_text");
		graphics.text(font, status, textX, cardY + 14, statusColor, false);
		if (ownSite) {
			int ratioX = cardX + cardWidth - CALLOUT_PAD - font.width(progressText);
			graphics.text(font, progressText, ratioX, cardY + 14, theme.colour("banner_text"), false);
			drawProgressBar(graphics, textX, cardY + 23, textWidth, progressRatio);
		}
	}

	private MapProjection projection() {
		return new MapProjection(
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

	private void drawTerrain(OwoUIGraphics graphics, MapProjection proj) {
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
		graphics.blit(view, sampler, drawX0, drawY0, drawX1, drawY1,
			fraction(drawX0 - mapLeft, spanX), fraction(drawX1 - mapLeft, spanX),
			fraction(drawY0 - mapTop, spanY), fraction(drawY1 - mapTop, spanY));
	}

	private static float fraction(double part, double whole) {
		return (float) Math.clamp(part / whole, 0.0, 1.0);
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

	private void drawRing(OwoUIGraphics graphics, MapProjection proj) {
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

	private void addBuildings(List<SpriteEntry> entries, MapProjection proj, List<ViewPart.Outline> outlines,
			Optional<String> settlement) {
		for (ViewPart.Outline outline : outlines) {
			Box foot = proj.box(outline.minX(), outline.minZ(), outline.maxX() + 1, outline.maxZ() + 1);
			int footW = Math.max(4, foot.right() - foot.left());
			int footH = Math.max(4, foot.bottom() - foot.top());
			MapSpriteRegistry.Sprite sprite = MapSpriteRegistry.building(outline.definitionId(), proj.rotation());
			int drawW = Math.max(MIN_BUILDING_PX, Math.round(Math.max(footW, footH) * 1.15f));
			int drawH = Math.round(drawW * (sprite.height() / (float) sprite.width()));
			int spriteLeft = (foot.left() + foot.right() - drawW) / 2;
			int spriteTop = foot.bottom() - drawH + 1;
			if (frame().touches(spriteLeft, spriteTop, spriteLeft + drawW, spriteTop + drawH)) {
				entries.add(new BuildingEntry(foot.bottom(), foot.left(), outline.site() ? 2 : 1, outline, settlement,
					sprite, spriteLeft, spriteTop, drawW, drawH, foot.left(), foot.top(), foot.right(), foot.bottom()));
			}
		}
	}

	private List<SpriteEntry> collectSprites(MapProjection proj) {
		List<SpriteEntry> entries = new ArrayList<>();
		MapSpriteRegistry.Sprite treeSample = MapSpriteRegistry.tree(false);
		int treeW = Math.clamp(Math.round(proj.pixelScale() * 7.5f), 8, 22);
		int treeH = Math.round(treeW * (treeSample.height() / (float) treeSample.width()));
		for (MapTerrainBaker.TreeAnchor tree : terrainTexture.trees()) {
			int footX = (int) Math.round(proj.screenX(tree.worldX() + 0.5, tree.worldZ() + 0.85));
			int footY = (int) Math.round(proj.screenY(tree.worldX() + 0.5, tree.worldZ() + 0.85));
			if (!frame().touches(footX - treeW / 2, footY - treeH, footX - treeW / 2 + treeW, footY + 1)
				|| nearAnyBuilding(tree.worldX(), tree.worldZ())) {
				continue;
			}
			entries.add(new TreeEntry(footY, footX, footX - treeW / 2, footY - treeH,
				treeW, treeH, footX, footY, tree.pine()));
		}
		addBuildings(entries, proj, markers.buildings(), Optional.empty());
		for (ViewPart.SettlementShape settlement : otherSettlements) {
			addBuildings(entries, proj, settlement.buildings(), Optional.of(settlement.name()));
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

	private void drawLinks(OwoUIGraphics graphics, MapProjection proj) {
		for (ViewPart.LinkRow link : links) {
			drawLine(graphics, proj, link.fromAt(), link.toAt(), theme.colour(Sections.linkToken(link.state())));
			if (link.wire() != Telegraph.Wire.NONE) {
				drawWire(graphics, proj, link);
			}
		}
	}

	private void drawProposals(OwoUIGraphics graphics, MapProjection proj) {
		for (ViewPart.DealRow deal : deals) {
			for (int i = 1; i < deal.route().size(); i++) {
				drawLine(graphics, proj, deal.route().get(i - 1), deal.route().get(i), theme.colour("accent"));
			}
		}
	}

	private void drawWire(OwoUIGraphics graphics, MapProjection proj, ViewPart.LinkRow link) {
		boolean cut = link.wire() == Telegraph.Wire.CUT;
		int wire = theme.colour(cut ? "negative" : "map_ring");
		int pole = theme.colour("map_ring_shadow");
		double x0 = proj.screenX(link.fromAt().x() + 0.5, link.fromAt().z() + 0.5);
		double y0 = proj.screenY(link.fromAt().x() + 0.5, link.fromAt().z() + 0.5);
		double x1 = proj.screenX(link.toAt().x() + 0.5, link.toAt().z() + 0.5);
		double y1 = proj.screenY(link.toAt().x() + 0.5, link.toAt().z() + 0.5);
		int steps = Math.max(1, (int) Math.hypot(x1 - x0, y1 - y0));
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			int px = (int) Math.round(x0 + (x1 - x0) * t);
			int top = (int) Math.round(y0 + (y1 - y0) * t) - WIRE_HEIGHT;
			int along = i % POLE_STEP_PX;
			if (!insideRect(px, top, x, y, width, height)) {
				continue;
			}
			if (along == 0) {
				graphics.fill(px, top, px + 1, top + WIRE_HEIGHT, pole);
				graphics.fill(px - 1, top, px + 2, top + 1, pole);
			} else if (!cut || along < POLE_STEP_PX / 3 || along > 2 * POLE_STEP_PX / 3) {
				graphics.fill(px, top, px + 1, top + 1, wire);
			}
		}
	}

	private static void drawLine(OwoUIGraphics graphics, MapProjection proj, Pos from, Pos to, int colour) {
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

	private void drawCitizens(OwoUIGraphics graphics, MapProjection proj) {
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
