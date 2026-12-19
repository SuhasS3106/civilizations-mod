package io.github.suhass3106.civilizations.tools;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.tools.TemplateContract.Size;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NbtIo;

public final class StandInTemplates {
	private StandInTemplates() {
	}

	public static void main(String[] args) throws IOException {
		for (var entry : TemplateContract.SIZES.entrySet()) {
			String name = entry.getKey();
			if (TemplateContract.structure(name).isEmpty()) {
				Path target = Path.of(args[0]).resolve(name + ".nbt");
				Files.createDirectories(target.getParent());
				NbtIo.writeCompressed(TemplateBaker.bake(name, box(name, entry.getValue())), target);
			}
		}
	}

	private static List<String> box(String name, Size size) {
		List<String> lines = new ArrayList<>(List.of("size " + size.x() + " " + size.y() + " " + size.z(),
			"key # minecraft:polished_andesite", "key E " + TemplateBaker.ENTRANCE_KEY));
		for (int y = 0; y < size.y(); y++) {
			lines.add("layer " + y);
			for (int z = 0; z < size.z(); z++) {
				StringBuilder row = new StringBuilder();
				for (int x = 0; x < size.x(); x++) {
					boolean entrance = y == 1 && x == size.x() / 2 && z == size.z() - 1;
					boolean passage = name.startsWith("gate/") && TemplateContract.inPassage(new Pos(x, y, z));
					row.append(entrance ? 'E' : passage ? '.' : '#');
				}
				lines.add(row.toString());
			}
		}
		return lines;
	}
}
