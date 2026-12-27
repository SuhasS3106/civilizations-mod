package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.military.craft.GunPlaces;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.craft.Attitude;
import io.github.suhass3106.civilizations.sim.military.craft.Barrel;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMoves;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.GunAim;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class GunPlacesTest {
	private static final Path PACK = Path.of("src/main/resources/data/civilizations");
	private static final String RAM = "civilizations:ram";
	private static final float PIXELS = 16;
	private static final double GROUND = 1.5;
	private static final double TOLERANCE = 0.1;
	private static final double FREE_SIGHT = 3;
	private static final double STEP = 0.1;
	private static final double THIN = 1.5;

	private static List<UnitType> crafts() {
		return TestCatalogs.units(PACK).stream()
			.filter(unit -> !unit.crew().seats().isEmpty() && !unit.id().equals(RAM)).toList();
	}

	private static ModelPart moved(UnitType unit, double yaw, double pitchChange) {
		ModelPart root = CraftLook.ALL.stream().filter(look -> look.model().equals(unit.body().model())).findFirst()
			.orElseThrow().body().get().bakeRoot();
		CraftRenderState state = new CraftRenderState();
		state.shape = CraftShape.of(unit);
		state.moves = new CraftMoves.View(0, 0, 0, 0, 0, (float) yaw, (float) pitchChange);
		new MovingParts(root).move(state);
		return root;
	}

	private static Vec3d local(Vector3f point) {
		return new Vec3d(-point.x, GROUND - point.y, -point.z);
	}

	private static List<Vec3d> fronts(ModelPart root) {
		List<Vec3d> fronts = new ArrayList<>();
		root.visit(new PoseStack(), (pose, path, index, cube) -> {
			if (path.substring(path.lastIndexOf('/') + 1).startsWith("barrel")) {
				fronts.add(local(pose.pose().transformPosition((cube.minX + cube.maxX) / 2 / PIXELS,
					(cube.minY + cube.maxY) / 2 / PIXELS, cube.minZ / PIXELS, new Vector3f())));
			}
		});
		return fronts;
	}

	private static Barrel.Hull hull(UnitType unit) {
		boolean narrow = CraftShape.of(unit).kind() == CraftKind.HULL
			|| GunPlaces.of(unit.body().model()).stream().filter(b -> b.mount() == Barrel.Mount.TURRET).count() > 1;
		return new Barrel.Hull(Vec3d.ZERO, Attitude.of(0, 0, 0), 0, narrow);
	}

	private static Vec3d turnedAround(Vec3d place) {
		return new Vec3d(-place.x(), place.y(), place.z());
	}

	@Test
	void eachBarrelThatMovesHasATurnSpeed() {
		List<String> stuck = crafts().stream().map(unit -> unit.body().model())
			.filter(model -> GunPlaces.of(model).stream()
				.anyMatch(barrel -> barrel.mount().moves() && barrel.elevates() && barrel.turnSpeed() <= 0)).toList();
		assertEquals(List.of(), stuck);
	}

	@Test
	void eachWeaponOfACraftHasABarrel() {
		List<String> missing = crafts().stream().flatMap(unit -> unit.weapons().stream()
			.filter(weapon -> GunPlaces.of(unit.body().model(), weapon).isEmpty())
			.map(weapon -> unit.id() + " " + weapon)).toList();
		assertEquals(List.of(), missing);
	}

	@Test
	void endOfTheBarrelAgreesWithTheModel() {
		List<String> wrong = new ArrayList<>();
		int checked = 0;
		for (UnitType unit : crafts()) {
			for (Barrel barrel : GunPlaces.of(unit.body().model())) {
				if (!barrel.mount().moves() || barrel.weapon().isPresent()) {
					continue;
				}
				for (double yaw : new double[] {0, 60, -100}) {
					for (double pitch : new double[] {barrel.lowest(), barrel.highest()}) {
						List<Vec3d> fronts = fronts(moved(unit, yaw, pitch - barrel.rest()));
						for (int shot = 0; shot < barrel.ends().size(); shot++) {
							Vec3d end = turnedAround(barrel.end(hull(unit), new GunAim(yaw, pitch), shot));
							double away = fronts.stream().mapToDouble(front -> front.subtract(end).length()).min().orElse(99);
							checked++;
							if (away > TOLERANCE) {
								wrong.add("%s yaw %.0f pitch %.0f: %.2f".formatted(unit.id(), yaw, pitch, away));
							}
						}
					}
				}
			}
		}
		assertEquals(List.of(), wrong);
		assertTrue(checked > 100);
	}

	private static boolean isBlocked(ModelPart root, Vec3d eye, Vec3d way) {
		boolean[] blocked = new boolean[1];
		root.visit(new PoseStack(), (pose, path, index, cube) -> {
			if (Math.min(cube.maxX - cube.minX, cube.maxZ - cube.minZ) < THIN) {
				return;
			}
			var back = pose.pose().invert(new org.joml.Matrix4f());
			for (double far = 0; far <= FREE_SIGHT; far += STEP) {
				Vec3d at = eye.add(way.scale(far));
				Vector3f in = back.transformPosition(new Vector3f((float) -at.x(), (float) (GROUND - at.y()),
					(float) -at.z())).mul(PIXELS);
				blocked[0] |= in.x > cube.minX && in.x < cube.maxX && in.y > cube.minY && in.y < cube.maxY
					&& in.z > cube.minZ && in.z < cube.maxZ;
			}
		});
		return blocked[0];
	}

	@Test
	void gunnerSeesPastTheGun() {
		List<String> wrong = new ArrayList<>();
		for (UnitType unit : crafts()) {
			Barrel barrel = GunPlaces.main(unit.body().model()).orElse(null);
			if (barrel == null || CraftShape.of(unit).kind() == CraftKind.HULL) {
				continue;
			}
			for (double pitch : new double[] {5, 0, -20}) {
				Vec3d eye = barrel.eye(hull(unit), 0, pitch).orElseThrow();
				ModelPart root = moved(unit, 0, barrel.limited(new GunAim(0, pitch)).pitch() - barrel.rest());
				if (isBlocked(root, eye, new GunAim(0, pitch).way())) {
					wrong.add("%s pitch %.0f".formatted(unit.id(), pitch));
				}
			}
		}
		assertEquals(List.of(), wrong);
	}

	@Test
	void eachTurretGunHasASight() {
		List<String> missing = crafts().stream().filter(unit -> CraftShape.of(unit).kind() != CraftKind.HULL)
			.flatMap(unit -> GunPlaces.main(unit.body().model()).filter(barrel -> barrel.sight().isEmpty())
				.map(barrel -> unit.id()).stream()).toList();
		assertEquals(List.of(), missing);
		assertTrue(Stream.of("tank", "coast_gun").allMatch(name ->
			GunPlaces.main("civilizations:" + name).flatMap(Barrel::sight).isPresent()));
	}
}
