package io.github.suhass3106.civilizations.client.craft;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMoves;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

final class MovingParts {
	private static final float PIXELS = 16;
	private static final float LINK_STEP = 4;
	private static final float HIGHEST_BARREL = -30;
	private static final float LOWEST_BARREL = 8;
	private static final float RECOIL = 4;
	private static final float RECOIL_TICKS = 3;
	private static final float RUDDER_TURN = 0.5F;
	private static final float RAMP_TURN = 1.85F;
	private static final float RADAR_SPEED = 0.05F;
	private static final float PENNANT_SPEED = 0.15F;
	private static final float PENNANT_SWING = 0.25F;
	private static final float FLAME_SPEED = 0.9F;
	private static final float FLAME_CHANGE = 0.2F;
	private static final float FREE_ARC = 110;
	private static final float LAST_ARC = 150;

	enum Kind {
		TURRET("turret"),
		BARREL("barrel"),
		WHEEL("wheel"),
		LINKS_A("links_a"),
		LINKS_B("links_b"),
		PROPELLER("propeller"),
		TAIL_ROTOR("tail_rotor"),
		RADAR("rotor_radar"),
		ROTOR("rotor"),
		GEAR("gear"),
		RUDDER("rudder"),
		RAMP("ramp"),
		PENNANT("pennant"),
		FLAME("flame");

		private final String prefix;

		Kind(String prefix) {
			this.prefix = prefix;
		}

		static Optional<Kind> of(String bone) {
			for (Kind kind : values()) {
				if (bone.startsWith(kind.prefix)) {
					return Optional.of(kind);
				}
			}
			return Optional.empty();
		}
	}

	private final Map<Kind, List<ModelPart>> parts = new EnumMap<>(Kind.class);

	MovingParts(ModelPart root) {
		Set<String> found = new HashSet<>();
		root.visit(new PoseStack(), (pose, path, index, cube) -> collect(root, path, found));
	}

	private void collect(ModelPart root, String path, Set<String> found) {
		ModelPart part = root;
		Set<Kind> above = new HashSet<>();
		StringBuilder at = new StringBuilder();
		for (String bone : path.split("/")) {
			if (bone.isEmpty()) {
				continue;
			}
			part = part.getChild(bone);
			at.append('/').append(bone);
			Optional<Kind> kind = Kind.of(bone);
			if (kind.isPresent() && above.add(kind.get()) && found.add(at.toString())) {
				parts.computeIfAbsent(kind.get(), key -> new ArrayList<>()).add(part);
			}
		}
	}

	List<ModelPart> of(Kind kind) {
		return parts.getOrDefault(kind, List.of());
	}

	void move(CraftRenderState state) {
		CraftMoves.View moves = state.moves;
		aim(state);
		roll(moves.distance() * PIXELS);
		of(Kind.PROPELLER).forEach(part -> part.zRot += moves.spin());
		of(Kind.ROTOR).forEach(part -> part.yRot += moves.spin());
		of(Kind.TAIL_ROTOR).forEach(part -> part.xRot += moves.spin());
		of(Kind.RADAR).forEach(part -> part.yRot += state.ageInTicks * RADAR_SPEED);
		of(Kind.RUDDER).forEach(part -> part.yRot -= moves.turn() * RUDDER_TURN);
		of(Kind.RAMP).forEach(part -> part.xRot += moves.ramp() * RAMP_TURN);
		of(Kind.GEAR).forEach(part -> {
			part.xRot += moves.gear() * Mth.HALF_PI;
			part.visible = moves.gear() < 1;
		});
		of(Kind.PENNANT).forEach(part ->
			part.yRot += Mth.sin(state.ageInTicks * PENNANT_SPEED + part.z) * PENNANT_SWING);
		of(Kind.FLAME).forEach(part ->
			part.yScale = 1 + Mth.sin(state.ageInTicks * FLAME_SPEED + part.yRot) * FLAME_CHANGE);
	}

	private void roll(float pixels) {
		of(Kind.WHEEL).forEach(part -> part.xRot += pixels / Math.max(1, -part.y));
		boolean even = Math.floorMod(Mth.floor(pixels / LINK_STEP), 2) == 0;
		of(Kind.LINKS_A).forEach(part -> part.visible = even);
		of(Kind.LINKS_B).forEach(part -> part.visible = !even);
	}

	private void aim(CraftRenderState state) {
		List<ModelPart> turrets = of(Kind.TURRET);
		boolean blocked = turrets.size() > 1 || state.shape.kind() == CraftKind.HULL;
		for (ModelPart turret : turrets) {
			float turn = Mth.wrapDegrees(state.moves.aimYaw() - turret.yRot * Mth.RAD_TO_DEG);
			turret.yRot += (blocked ? inArc(turn) : turn) * Mth.DEG_TO_RAD;
		}
		float kick = RECOIL * (float) Math.exp(-state.attackAge / RECOIL_TICKS);
		for (ModelPart barrel : of(Kind.BARREL)) {
			barrel.xRot += Mth.clamp(state.moves.aimPitch(), HIGHEST_BARREL, LOWEST_BARREL) * Mth.DEG_TO_RAD;
			barrel.y -= Mth.sin(barrel.xRot) * kick;
			barrel.z += Mth.cos(barrel.xRot) * kick;
		}
	}

	static float inArc(float turn) {
		return turn * Mth.clamp((LAST_ARC - Math.abs(turn)) / (LAST_ARC - FREE_ARC), 0, 1);
	}
}
