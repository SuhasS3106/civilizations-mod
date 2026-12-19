package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.world.CivSavedData;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SaveFileTest {
	@Test
	void saveFileIsInTheNamespaceFolder() {
		Path folder = Path.of("world", "data");
		assertEquals(folder.resolve("civilizations").resolve("state.dat"), CivSavedData.saveFile(folder));
	}

	@Test
	void anOldWorldIsNamedInTheProblem(@TempDir Path folder) throws IOException {
		CompoundTag state = new CompoundTag();
		state.putInt("schemaVersion", 1);
		CompoundTag data = new CompoundTag();
		data.put("state", state);
		CompoundTag root = new CompoundTag();
		root.put("data", data);
		Path file = folder.resolve("state.dat");
		NbtIo.writeCompressed(root, file);
		String problem = CivSavedData.problem(file);
		assertTrue(problem.contains(StateCodecs.OLD_WORLD), problem);
	}
}
