package io.github.suhass3106.civilizations.client.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.client.craft.MovingParts.Kind;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMoves;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class CraftLookTest {
	private static final float PIXELS = 16;
	private static final double WIDER = 0.5;
	private static final Map<String, Double> OARS_DECKS_AND_PLANES = Map.of("civilizations:galley", 3.75,
		"civilizations:aircraft_carrier", 0.7, "civilizations:jet_carrier", 0.7, "civilizations:submarine", 0.95);
	private static final double GROUND = 1.5;
	private static final Path PACK = Path.of("src/main/resources/data/civilizations");

	private static final Map<String, CraftLook> LOOKS = CraftLook.ALL.stream()
		.collect(Collectors.toMap(CraftLook::model, Function.identity()));

	private static final class Bounds {
		private final Vector3f low = new Vector3f(Float.MAX_VALUE);
		private final Vector3f high = new Vector3f(-Float.MAX_VALUE);

		private void add(Vector3f point) {
			low.min(point);
			high.max(point);
		}
	}

	private static List<UnitType> craft() {
		return TestCatalogs.units(PACK).stream().filter(unit -> !unit.crew().seats().isEmpty()).toList();
	}

	private static ModelPart model(UnitType unit) {
		return LOOKS.get(unit.body().model()).body().get().bakeRoot();
	}

	private static Bounds bounds(ModelPart root) {
		Bounds bounds = new Bounds();
		root.visit(new PoseStack(), (pose, path, index, cube) -> {
			if (path.contains("rotor")) {
				return;
			}
			for (float x : new float[] {cube.minX, cube.maxX}) {
				for (float z : new float[] {cube.minZ, cube.maxZ}) {
					bounds.add(pose.pose().transformPosition(x / PIXELS, cube.minY / PIXELS, z / PIXELS, new Vector3f()));
				}
			}
		});
		return bounds;
	}

	@Test
	void eachCraftUnitHasItsOwnLook() {
		List<String> missing = craft().stream().filter(unit -> !LOOKS.containsKey(unit.body().model()))
			.map(UnitType::id).toList();
		assertEquals(List.of(), missing);
	}

	@Test
	void eachKindOfSampleCraftHasAStandIn() {
		for (CraftKind kind : CraftKind.values()) {
			assertTrue(LOOKS.containsKey(CraftLook.standIn(kind)), kind.name());
		}
	}

	@Test
	void modelIsAsWideAndLongAsItsHull() {
		List<String> wrong = new ArrayList<>();
		for (UnitType unit : craft()) {
			Bounds bounds = bounds(model(unit));
			double width = bounds.high.x - bounds.low.x;
			double length = bounds.high.z - bounds.low.z;
			boolean wings = CraftShape.of(unit).kind().flies();
			double overhang = OARS_DECKS_AND_PLANES.getOrDefault(unit.id(), WIDER);
			if (!wings && width > unit.body().width() + 2 * overhang || length < unit.body().length() / 2) {
				wrong.add("%s: %.1f x %.1f, hull %.1f x %.1f".formatted(unit.id(), width, length, unit.body().width(),
					unit.body().length()));
			}
		}
		assertEquals(List.of(), wrong);
	}

	@Test
	void helmIsOnTheModel() {
		List<String> wrong = new ArrayList<>();
		for (UnitType unit : craft()) {
			UnitType.Helm helm = CraftShape.of(unit).helm();
			Bounds bounds = bounds(model(unit));
			double top = GROUND - bounds.low.y;
			boolean inside = Math.abs(helm.ahead()) <= unit.body().length() / 2
				&& Math.abs(helm.right()) <= unit.body().width() / 2 && helm.height() <= top;
			if (!inside) {
				wrong.add("%s: helm %s, top %.1f".formatted(unit.id(), helm, top));
			}
		}
		assertEquals(List.of(), wrong);
	}

	@Test
	void bigShipsAreSteeredAboveTheirDeck() {
		List<String> wrong = craft().stream().filter(unit -> unit.body().helm().isPresent())
			.filter(unit -> unit.body().helm().get().height() < unit.body().seatHeight()).map(UnitType::id).toList();
		assertEquals(List.of(), wrong);
	}

	@Test
	void wheelsRollForwardAndTracksChangeTheirLinks() {
		ModelPart root = LOOKS.get("civilizations:tank").body().get().bakeRoot();
		MovingParts parts = new MovingParts(root);
		assertEquals(12, parts.of(Kind.WHEEL).size());
		CraftRenderState state = new CraftRenderState();
		state.moves = new CraftMoves.View(0.25F, 0, 0, 0, 0, 0, 0);
		parts.move(state);
		assertTrue(parts.of(Kind.WHEEL).getFirst().xRot > 0);
		assertFalse(parts.of(Kind.LINKS_A).getFirst().visible);
		assertTrue(parts.of(Kind.LINKS_B).getFirst().visible);
	}

	@Test
	void tankTurretFollowsTheLookAndBarrelKicksBack() {
		ModelPart root = LOOKS.get("civilizations:tank").body().get().bakeRoot();
		MovingParts parts = new MovingParts(root);
		float rest = parts.of(Kind.BARREL).getFirst().z;
		CraftRenderState state = new CraftRenderState();
		state.attackAge = 0;
		state.moves = new CraftMoves.View(0, 0, 0, 0, 0, 90, 0);
		parts.move(state);
		assertEquals(Math.PI / 2, parts.of(Kind.TURRET).getFirst().yRot, 1e-4);
		assertTrue(parts.of(Kind.BARREL).getFirst().z > rest);
	}

	@Test
	void turretBehindTheBridgeStaysWhenTheLookIsAhead() {
		assertEquals(0, MovingParts.inArc(180));
		assertEquals(90, MovingParts.inArc(90));
	}

	@Test
	void movingCraftHaveTheirMovingParts() {
		List<String> wrong = new ArrayList<>();
		for (UnitType unit : craft()) {
			CraftLook look = LOOKS.get(unit.body().model());
			if (look.keys().isPresent()) {
				continue;
			}
			MovingParts parts = new MovingParts(model(unit));
			boolean moves = List.of(Kind.values()).stream().anyMatch(kind -> !parts.of(kind).isEmpty());
			if (!moves) {
				wrong.add(unit.id());
			}
		}
		assertEquals(List.of(), wrong);
	}
}
