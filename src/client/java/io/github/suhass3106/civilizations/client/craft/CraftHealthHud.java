package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftPart;
import io.github.suhass3106.civilizations.military.craft.DeckAnchor;
import io.github.suhass3106.civilizations.network.CraftPayloads.CraftHit;
import io.github.suhass3106.civilizations.sim.military.craft.PartHealth;
import java.util.Optional;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

final class CraftHealthHud {
	private static final int GREEN = 0xFF7CFC8A;
	private static final int AMBER = 0xFFFFAA00;
	private static final int RED = 0xFFFF5544;
	private static final int WHITE = 0xFFFFFFFF;
	private static final int DARK = 0x90000000;
	private static final double SIGHT = 128;
	private static final double ABOVE_THE_CRAFT = 0.8;
	private static final int SHOWN_AFTER_A_LOOK = 20;
	private static final int SHOWN_AFTER_A_HIT = 80;
	private static final int BAR_WIDTH = 90;
	private static final int BAR_HEIGHT = 5;
	private static final int PART_HEIGHT = 2;
	private static final int PART_GAP = 4;
	private static final int TEXT_HEIGHT = 10;
	private static final int HEIGHT = 30;
	private static final int MARGIN = 10;
	private static final int OWN_ABOVE_THE_BOTTOM = 84;
	private static final float TRAIL_SPEED = 0.02F;
	private static final int MARKER_TICKS = 4;
	private static final int DESTROYED_TICKS = 14;
	private static final int MARKER_GAP = 4;
	private static final int MARKER_ARM = 5;

	private static CraftBody target;
	private static Vec3 place = Vec3.ZERO;
	private static PartHealth health;
	private static float trail;
	private static int shownTicks;
	private static int markerTicks;
	private static boolean isDestroyed;

	private CraftHealthHud() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(CraftHit.TYPE, (payload, context) -> hit(context.client(), payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> forget());
		ClientTickEvents.END_CLIENT_TICK.register(CraftHealthHud::tick);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "craft_health"),
			CraftHealthHud::draw);
	}

	private static void forget() {
		target = null;
		health = null;
		shownTicks = 0;
		markerTicks = 0;
		isDestroyed = false;
	}

	private static void hit(Minecraft client, CraftHit hit) {
		if (client.level == null) {
			return;
		}
		if (client.level.getEntity(hit.craft()) instanceof CraftBody body) {
			show(body, SHOWN_AFTER_A_HIT);
		}
		isDestroyed = hit.isDestroyed();
		markerTicks = isDestroyed ? DESTROYED_TICKS : MARKER_TICKS;
		if (isDestroyed && health != null && target != null && target.getId() == hit.craft()) {
			health = health.destroyed();
			shownTicks = SHOWN_AFTER_A_HIT;
		}
		client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, isDestroyed ? 0.6F : 1.4F,
			0.3F));
	}

	private static void show(CraftBody body, int ticks) {
		if (!body.partHealth().isKnown()) {
			return;
		}
		if (target != body) {
			target = body;
			isDestroyed = false;
			health = body.partHealth();
			trail = health.body();
		}
		shownTicks = Math.max(shownTicks, ticks);
	}

	private static void tick(Minecraft client) {
		if (client.player == null || client.level == null) {
			forget();
			return;
		}
		markerTicks = Math.max(0, markerTicks - 1);
		shownTicks = Math.max(0, shownTicks - 1);
		if (shownTicks == 0) {
			target = null;
			health = null;
		}
		if (!isDestroyed || shownTicks == 0) {
			aimedAt(client).ifPresent(body -> show(body, SHOWN_AFTER_A_LOOK));
		}
		if (target != null) {
			if (!target.isRemoved() && !isDestroyed) {
				health = target.partHealth();
			}
			trail = Math.max(health.body(), trail - TRAIL_SPEED);
		}
	}

	private static Optional<CraftBody> own(LocalPlayer player) {
		return switch (player.getVehicle()) {
			case CraftBody body -> Optional.of(body);
			case DeckAnchor deck -> deck.craft();
			case null, default -> Optional.empty();
		};
	}

	private static Optional<CraftBody> craftOf(Entity entity) {
		return switch (entity) {
			case CraftBody body -> Optional.of(body);
			case CraftPart part -> part.craft();
			default -> Optional.empty();
		};
	}

	private static Optional<CraftBody> aimedAt(Minecraft client) {
		LocalPlayer player = client.player;
		Optional<CraftBody> own = own(player);
		Vec3 from = client.gameRenderer.mainCamera().position();
		Vec3 far = from.add(player.getViewVector(1).scale(SIGHT));
		Vec3 to = client.level.clip(new ClipContext(from, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			player)).getLocation();
		EntityHitResult seen = ProjectileUtil.getEntityHitResult(client.level, player, from, to, new AABB(from, to).inflate(1),
			entity -> craftOf(entity).filter(body -> own.filter(craft -> craft == body).isEmpty()).isPresent(), 0);
		return Optional.ofNullable(seen).flatMap(result -> craftOf(result.getEntity()));
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.gui.hud.isHidden()) {
			return;
		}
		own(client.player).filter(body -> body.partHealth().isKnown()).ifPresent(body ->
			drawBars(graphics, client.font, name(body), body.partHealth(), body.partHealth().body(), MARGIN,
				graphics.guiHeight() - OWN_ABOVE_THE_BOTTOM));
		if (target != null && health != null) {
			drawTarget(graphics, client, tracker.getGameTimeDeltaPartialTick(true));
		}
		if (markerTicks > 0) {
			drawMarker(graphics, isDestroyed ? RED : WHITE);
		}
	}

	private static void drawTarget(GuiGraphicsExtractor graphics, Minecraft client, float partialTick) {
		if (!target.isRemoved()) {
			place = target.getPosition(partialTick).add(0, target.shape().height() + ABOVE_THE_CRAFT, 0);
		}
		Vec3 onScreen = client.gameRenderer.projectPointToScreen(place);
		if (onScreen.z > 1) {
			return;
		}
		int x = (int) Math.round((onScreen.x + 1) / 2 * graphics.guiWidth()) - BAR_WIDTH / 2;
		int y = (int) Math.round((1 - onScreen.y) / 2 * graphics.guiHeight()) - HEIGHT;
		drawBars(graphics, client.font, name(target), health, trail, within(x, graphics.guiWidth() - BAR_WIDTH),
			within(y, graphics.guiHeight() / 2 - HEIGHT));
	}

	static int within(int wanted, int highest) {
		return Math.clamp(wanted, MARGIN, Math.max(MARGIN, highest - MARGIN));
	}

	private static Component name(CraftBody body) {
		Identifier unit = Identifier.parse(body.shape().model());
		return Component.translatableWithFallback("civilizations.unit." + unit.getNamespace() + "." + unit.getPath(),
			unit.getPath().replace('_', ' '));
	}

	static int percent(float part) {
		return part <= 0 ? 0 : Math.max(1, Math.round(part * 100));
	}

	static int colour(float part) {
		return part > 0.5F ? GREEN : part > 0.25F ? AMBER : RED;
	}

	private static void drawBars(GuiGraphicsExtractor graphics, Font font, Component name, PartHealth shown, float before,
			int left, int top) {
		graphics.text(font, Component.translatable("civilizations.craft_health.body", name, percent(shown.body())), left,
			top, WHITE);
		int bar = top + TEXT_HEIGHT;
		graphics.fill(left, bar, left + BAR_WIDTH, bar + BAR_HEIGHT, DARK);
		graphics.fill(left, bar, left + Math.round(BAR_WIDTH * before), bar + BAR_HEIGHT, WHITE);
		graphics.fill(left, bar, left + Math.round(BAR_WIDTH * shown.body()), bar + BAR_HEIGHT, colour(shown.body()));
		int parts = bar + BAR_HEIGHT + 1;
		int half = (BAR_WIDTH - PART_GAP) / 2;
		drawPart(graphics, font, "civilizations.craft_health.engine", shown.engine(), left, parts, half);
		drawPart(graphics, font, "civilizations.craft_health.weapon", shown.weapon(), left + half + PART_GAP, parts, half);
	}

	private static void drawPart(GuiGraphicsExtractor graphics, Font font, String key, float part, int left, int top,
			int width) {
		if (part < 0) {
			return;
		}
		graphics.fill(left, top, left + width, top + PART_HEIGHT, DARK);
		graphics.fill(left, top, left + Math.round(width * part), top + PART_HEIGHT, colour(part));
		graphics.text(font, Component.translatable(key), left, top + PART_HEIGHT + 1, part > 0 ? WHITE : RED);
	}

	private static void drawMarker(GuiGraphicsExtractor graphics, int colour) {
		int x = graphics.guiWidth() / 2;
		int y = graphics.guiHeight() / 2;
		for (int step = MARKER_GAP; step < MARKER_GAP + MARKER_ARM; step++) {
			graphics.fill(x - step, y - step, x - step + 1, y - step + 1, colour);
			graphics.fill(x + step, y - step, x + step + 1, y - step + 1, colour);
			graphics.fill(x - step, y + step, x - step + 1, y + step + 1, colour);
			graphics.fill(x + step, y + step, x + step + 1, y + step + 1, colour);
		}
	}
}
