package io.github.suhass3106.civilizations.client.debug;

import com.mojang.logging.LogUtils;
import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.network.BattleBenchPayload;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

public final class FrameBench {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int FRAMES_BEFORE = 1000;

	private static final LongArrayFIFOQueue latest = new LongArrayFIFOQueue();
	private static long[] before = {};
	private static LongArrayList during;
	private static int soldiers;
	private static long lastFrame;

	private FrameBench() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BattleBenchPayload.TYPE,
			(payload, context) -> change(context.client(), payload.soldiers()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> change(client, 0)));
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> frame());
	}

	private static void frame() {
		long now = System.nanoTime();
		long time = now - lastFrame;
		boolean first = lastFrame == 0;
		lastFrame = now;
		if (first) {
			return;
		}
		if (during != null) {
			during.add(time);
			return;
		}
		latest.enqueue(time);
		if (latest.size() > FRAMES_BEFORE) {
			latest.dequeueLong();
		}
	}

	private static void change(Minecraft client, int newSoldiers) {
		if (during != null && !during.isEmpty()) {
			write(client);
		}
		during = null;
		if (newSoldiers > 0) {
			before = new long[latest.size()];
			for (int i = 0; i < before.length; i++) {
				before[i] = latest.dequeueLong();
			}
			soldiers = newSoldiers;
			during = new LongArrayList();
		}
	}

	private static void write(Minecraft client) {
		String entry = String.format(Locale.ROOT, "%s, %d soldiers, view distance %d%n%s%n%s%n", LocalDateTime.now(),
			soldiers, client.options.getEffectiveRenderDistance(), line("before", before),
			line("during", during.toLongArray()));
		Path file = client.gameDirectory.toPath().resolve("logs").resolve("frame-bench.txt");
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, entry, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (IOException e) {
			LOGGER.error("The frame times were not written to {}", file, e);
		}
	}

	private static String line(String name, long[] frames) {
		if (frames.length == 0) {
			return name + ": no frames";
		}
		return String.format(Locale.ROOT, "%s: %d frames, p50=%.2f p95=%.2f max=%.2f ms", name, frames.length,
			TickSections.percentile(frames, 50), TickSections.percentile(frames, 95),
			TickSections.percentile(frames, 100));
	}
}
