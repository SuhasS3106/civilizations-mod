package io.github.suhass3106.civilizations.client.military;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class ClothesTest {
	private static int dyedCubes(Clothes clothes) {
		List<String> dyed = new ArrayList<>();
		clothes.body().bakeRoot().visit(new PoseStack(), (pose, path, index, cube) -> {
			if (path.contains("dye_")) {
				dyed.add(path);
			}
		});
		return dyed.size();
	}

	@Test
	void eachEraHasItsOwnClothes() {
		Set<String> known = Clothes.ALL.stream().map(Clothes::id).collect(Collectors.toSet());
		List<String> worn = TestCatalogs.eras().stream().map(EraType::clothes).toList();
		assertTrue(known.containsAll(worn), worn.toString());
		assertEquals(worn.size(), Set.copyOf(worn).size());
	}

	@Test
	void allClothesShowTheKingdomColour() {
		Clothes.ALL.forEach(clothes -> assertTrue(dyedCubes(clothes) >= 3, clothes.name()));
	}

	@Test
	void plainAndDyedModelsShowDifferentPieces() {
		for (Clothes clothes : Clothes.ALL) {
			ModelPart plain = clothes.body().bakeRoot();
			ModelPart dyed = clothes.body().bakeRoot();
			new ClothesModel(plain, false);
			new ClothesModel(dyed, true);
			assertFalse(plain.getChild("body").getChild("dye_body").visible, clothes.name());
			assertTrue(dyed.getChild("body").getChild("dye_body").visible, clothes.name());
			assertTrue(dyed.getChild("body").skipDraw, clothes.name());
		}
	}

	@Test
	void onlyTheTabardShowsTheArmour() {
		assertFalse(Clothes.hideArmour("civilizations:tabard"));
		assertTrue(Clothes.hideArmour("civilizations:battledress"));
		assertFalse(Clothes.hideArmour(""));
	}
}
