package io.github.suhass3106.civilizations.sim.world;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plant;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.PlantKind;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Plot;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.Street;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan.WallPart;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

final class PlanPrinter {
	private static final int SCALE = 2;

	private final SettlementPlan plan;
	private final int half;
	private final char[][] map;

	private PlanPrinter(SettlementPlan plan) {
		this.plan = plan;
		half = plan.site().capital() ? SettlementPlanner.HALF_CAPITAL : SettlementPlanner.HALF_VILLAGE;
		map = new char[2 * half / SCALE + 1][2 * half / SCALE + 1];
		Arrays.stream(map).forEach(row -> Arrays.fill(row, ' '));
	}

	public static void main(String[] args) throws IOException {
		TestShapes shapes = new TestShapes();
		StringBuilder text = new StringBuilder("# Settlement layouts\n\nThe task `printSettlements` makes this file. "
			+ "One character is 2 x 2 blocks. North is at the top.\n\n"
			+ "`B` bell, `T` town hall, `h` house, `S` storehouse, `W` warehouse, `R` station, `f` large field, "
			+ "`#` wall, `G` gate, `:` main street, `.` side street, `*` tree, `'` flower or bush.\n");
		for (boolean capital : new boolean[] {false, true}) {
			SettlementSite site = new SettlementSite(new SiteKey(0, 0, capital ? 0 : 1), capital, 0, 0, 70,
				"minecraft:plains", Long.parseLong(args[1]));
			text.append(capital ? "\n## Capital\n\n```text\n" : "\n## Village\n\n```text\n")
				.append(print(SettlementPlanner.plan(site, shapes), shapes)).append("```\n");
		}
		Files.writeString(Path.of(args[0]), text);
	}

	static String print(SettlementPlan plan, TemplateShapes shapes) {
		PlanPrinter printer = new PlanPrinter(plan);
		plan.plants().forEach(printer::plant);
		plan.streets().forEach(printer::street);
		printer.street(plan.square());
		for (WallPart part : plan.wall()) {
			printer.footprint(shapes, part.templateId(), part.rotation(), part.origin(),
				part.templateId().contains("gate") ? 'G' : '#');
		}
		for (Plot plot : plan.plots()) {
			printer.footprint(shapes, plot.templateId(), plot.rotation(), plot.origin(), letter(plot.definitionId()));
		}
		printer.set(plan.bell().x(), plan.bell().z(), 'B');
		StringBuilder text = new StringBuilder();
		Arrays.stream(printer.map).forEach(row -> text.append(new String(row).stripTrailing()).append('\n'));
		return text.toString();
	}

	private static char letter(String definitionId) {
		return switch (definitionId) {
			case Building.TOWN_HALL -> 'T';
			case Building.HOUSE -> 'h';
			case Building.STOREHOUSE -> 'S';
			case Building.WAREHOUSE -> 'W';
			case Building.TRAIN_STATION -> 'R';
			case Building.LARGE_FIELD -> 'f';
			default -> '?';
		};
	}

	private void street(Street street) {
		for (int x = street.minX(); x <= street.maxX(); x++) {
			for (int z = street.minZ(); z <= street.maxZ(); z++) {
				set(x, z, street.main() ? ':' : '.');
			}
		}
	}

	private void plant(Plant plant) {
		set(plant.pos().x(), plant.pos().z(), plant.kind() == PlantKind.TREE ? '*' : '\'');
	}

	private void footprint(TemplateShapes shapes, String templateId, int rotation, Pos origin, char letter) {
		List.copyOf(shapes.get(templateId, rotation).footprint())
			.forEach(p -> set(p.x() + origin.x(), p.z() + origin.z(), letter));
	}

	private void set(int x, int z, char letter) {
		map[(z - plan.site().z() + half) / SCALE][(x - plan.site().x() + half) / SCALE] = letter;
	}
}
