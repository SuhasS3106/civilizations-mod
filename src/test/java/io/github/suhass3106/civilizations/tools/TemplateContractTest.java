package io.github.suhass3106.civilizations.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TemplateContractTest {
	private static CompoundTag supplied(String name) {
		Optional<CompoundTag> structure = TemplateContract.structure(name);
		assumeTrue(structure.isPresent(), "the author has not supplied " + name);
		return structure.orElseThrow();
	}

	@ParameterizedTest
	@ValueSource(strings = {"large_field/level_1", "wall/level_1", "wall_corner/level_1", "gate/level_1",
		"army_camp/level_1", "army_camp/level_2", "field_camp/level_1", "hospital/level_1", "supply_depot/level_1",
		"stable/level_1", "portal_guard/level_1", "portal_building/level_1", "nether_road_straight/level_1",
		"nether_road_corner/level_1"})
	void suppliedTemplateHasTheAgreedSize(String name) {
		assertEquals(TemplateContract.SIZES.get(name), TemplateContract.size(supplied(name)));
	}

	@Test
	void suppliedGateHasAFreePassage() {
		CompoundTag gate = supplied("gate/level_1");
		ListTag palette = gate.getListOrEmpty("palette");
		ListTag blocks = gate.getListOrEmpty("blocks");
		for (int i = 0; i < blocks.size(); i++) {
			CompoundTag block = blocks.getCompoundOrEmpty(i);
			Pos pos = TemplateContract.position(block);
			String name = palette.getCompoundOrEmpty(block.getIntOr("state", 0)).getStringOr("Name", "");
			assertFalse(TemplateContract.solid(name) && TemplateContract.inPassage(pos), name + " in the passage at " + pos);
		}
	}
}
