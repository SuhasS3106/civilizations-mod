package io.github.suhass3106.chunkprofiler;

import net.minecraft.server.MinecraftServer;

interface Phase {
	String name();

	int chunks();

	void begin(MinecraftServer server);

	boolean advance(MinecraftServer server);

	void end(MinecraftServer server);

	default boolean measured() {
		return !name().equals("warm up");
	}
}
