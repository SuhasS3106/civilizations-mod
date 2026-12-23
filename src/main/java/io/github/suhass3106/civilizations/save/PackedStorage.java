package io.github.suhass3106.civilizations.save;

import java.io.IOException;
import net.minecraft.world.level.ChunkPos;

public interface PackedStorage {
	boolean civilizations$write(ChunkPos pos, PackedChunk chunk) throws IOException;
}
