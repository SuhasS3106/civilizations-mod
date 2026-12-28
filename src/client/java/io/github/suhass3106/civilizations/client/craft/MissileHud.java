package io.github.suhass3106.civilizations.client.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.MissileProjectile;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class MissileHud {
	private static final int GREEN = 0xFF7CFC8A;
	private static final int AMBER = 0xFFFFAA00;
	private static final int RED = 0xFFFF5544;
	private static final int DARK = 0x90000000;
	private static final int TICKS_PER_SECOND = 20;
	private static final int MARGIN = 10;
	private static final int ROW = 12;
	private static final int BAR_WIDTH = 80;
	private static final int BAR_HEIGHT = 5;
	private static final int GAP = 5;
	private static final int ARM = 8;
	private static final int SIDE_OFFSET = 90;
	private static final float LOW_FUEL = 0.2F;
	private static final double RANGE_LOOKAHEAD = 300.0;
	private static final float PIXELS_PER_DEGREE = 2.0F;

	private MissileHud() {
	}

	static void register() {
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "missile"),
			MissileHud::draw);
	}

	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker tracker) {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.player == null) {
			return;
		}
		if (MissileSeat.impactNoiseTicks() > 0) {
			int width = graphics.guiWidth();
			int height = graphics.guiHeight();
			graphics.fill(0, 0, width, height, 0xCC101010);
			DroneHud.drawNoise(graphics, width, height, 1.0F, client.level.getGameTime());
			return;
		}
		Optional<MissileProjectile> found = MissileSeat.active();
		if (found.isEmpty()) {
			return;
		}
		MissileProjectile missile = found.get();
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		int centre = width / 2;
		int middle = height / 2;
		drawCross(graphics, centre, middle);
		float dy = Mth.wrapDegrees(MissileSeat.wantedYaw() - missile.noseYaw());
		float dp = MissileSeat.wantedPitch() - missile.nosePitch();
		int aimX = Math.clamp(centre + Math.round(dy * PIXELS_PER_DEGREE), MARGIN, width - MARGIN);
		int aimY = Math.clamp(middle + Math.round(dp * PIXELS_PER_DEGREE), MARGIN, height - MARGIN);
		drawCircle(graphics, aimX, aimY, AMBER);
		long speedBps = Math.round(MissileSeat.speed() * TICKS_PER_SECOND);
		int groundY = client.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			Mth.floor(missile.getX()), Mth.floor(missile.getZ()));
		long altitude = Math.max(0, Math.round(missile.getY() - groundY));
		Component speedText = Component.translatable("civilizations.missile.speed", speedBps);
		Component altText = Component.translatable("civilizations.missile.height", altitude);
		graphics.text(client.font, altText, Math.max(MARGIN, centre - SIDE_OFFSET - client.font.width(altText)),
			middle - ROW, GREEN);
		graphics.text(client.font, speedText, Math.max(MARGIN, centre - SIDE_OFFSET - client.font.width(speedText)),
			middle + 2, GREEN);
		Vec3 from = missile.position();
		Vec3 dir = Vec3.directionFromRotation(missile.getXRot(), missile.getYRot());
		BlockHitResult hit = client.level.clip(new ClipContext(from, from.add(dir.scale(RANGE_LOOKAHEAD)),
			ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, missile));
		Component rangeText = hit.getType() != HitResult.Type.MISS
			? Component.translatable("civilizations.missile.ground_ahead",
				Math.round(from.distanceTo(hit.getLocation())))
			: Component.translatable("civilizations.missile.ground_clear");
		graphics.text(client.font, rangeText,
			Math.min(width - MARGIN - client.font.width(rangeText), centre + SIDE_OFFSET), middle - ROW / 2, GREEN);
		float fuel = MissileSeat.fuel();
		int fuelColor = fuel < LOW_FUEL ? RED : GREEN;
		Component fuelLabel = Component.translatable("civilizations.missile.fuel", Math.round(fuel * 100));
		int barLeft = centre - BAR_WIDTH / 2;
		int barTop = height - MARGIN - BAR_HEIGHT;
		graphics.centeredText(client.font, fuelLabel, centre, barTop - ROW, fuelColor);
		graphics.fill(barLeft, barTop, barLeft + BAR_WIDTH, barTop + BAR_HEIGHT, DARK);
		graphics.fill(barLeft, barTop, barLeft + Math.round(BAR_WIDTH * fuel), barTop + BAR_HEIGHT, fuelColor);
	}

	private static void drawCross(GuiGraphicsExtractor graphics, int centre, int middle) {
		graphics.fill(centre - GAP - ARM, middle, centre - GAP, middle + 1, GREEN);
		graphics.fill(centre + GAP + 1, middle, centre + GAP + ARM + 1, middle + 1, GREEN);
		graphics.fill(centre, middle - GAP - ARM, centre + 1, middle - GAP, GREEN);
		graphics.fill(centre, middle + GAP + 1, centre + 1, middle + GAP + ARM + 1, GREEN);
	}

	private static void drawCircle(GuiGraphicsExtractor graphics, int cx, int cy, int color) {
		int r = 6;
		graphics.fill(cx - r, cy - r, cx + r + 1, cy - r + 1, color);
		graphics.fill(cx - r, cy + r, cx + r + 1, cy + r + 1, color);
		graphics.fill(cx - r, cy - r, cx - r + 1, cy + r + 1, color);
		graphics.fill(cx + r, cy - r, cx + r + 1, cy + r + 1, color);
	}
}
