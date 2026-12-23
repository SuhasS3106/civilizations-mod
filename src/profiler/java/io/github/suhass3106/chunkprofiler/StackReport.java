package io.github.suhass3106.chunkprofiler;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.text.ParseException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordingFile;

final class StackReport {
	private static final int ROWS = 45;
	private static final Set<String> WAITS =
		Set.of("jdk.JavaMonitorEnter", "jdk.JavaMonitorWait", "jdk.ThreadPark");

	private final Recording recording;
	private final Map<String, Integer> threads = new HashMap<>();
	private final Map<String, Integer> entries = new HashMap<>();
	private final Map<String, Integer> inclusive = new HashMap<>();
	private final Map<String, Long> waits = new HashMap<>();
	private int samples;
	private int modSamples;

	private StackReport(Recording recording) {
		this.recording = recording;
	}

	static StackReport start() {
		try {
			Recording recording = new Recording(Configuration.getConfiguration("profile"));
			recording.enable("jdk.ExecutionSample").withPeriod(Duration.ofMillis(10));
			WAITS.forEach(wait -> recording.enable(wait).withThreshold(Duration.ofMillis(1)));
			recording.start();
			return new StackReport(recording);
		} catch (IOException | ParseException e) {
			throw new IllegalStateException(e);
		}
	}

	List<String> finish() {
		Path file = Path.of(System.getProperty("chunkProfiler.report") + ".jfr");
		try {
			recording.stop();
			recording.dump(file);
			recording.close();
			try (RecordingFile events = new RecordingFile(file)) {
				while (events.hasMoreEvents()) {
					read(events.readEvent());
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return lines();
	}

	private void read(RecordedEvent event) {
		if (event.getStackTrace() == null) {
			return;
		}
		List<RecordedFrame> frames = event.getStackTrace().getFrames();
		if (event.getEventType().getName().equals("jdk.ExecutionSample")) {
			sample(frames, event.getThread("sampledThread").getJavaName());
		} else if (WAITS.contains(event.getEventType().getName())) {
			frames.stream().map(StackReport::name).filter(StackReport::isMod).reduce((inner, outer) -> outer)
				.ifPresent(entry -> waits.merge(entry, event.getDuration().toMillis(), Long::sum));
		}
	}

	private void sample(List<RecordedFrame> frames, String thread) {
		samples++;
		threads.merge(String.valueOf(thread).replaceAll("\\d+$", "#"), 1, Integer::sum);
		Set<String> mine = new LinkedHashSet<>();
		frames.stream().map(StackReport::name).filter(StackReport::isMod).forEach(mine::add);
		if (!mine.isEmpty()) {
			modSamples++;
			entries.merge(mine.stream().reduce((inner, outer) -> outer).orElseThrow(), 1, Integer::sum);
			mine.forEach(name -> inclusive.merge(name, 1, Integer::sum));
		}
	}

	private static String name(RecordedFrame frame) {
		return frame.getMethod().getType().getName() + "." + frame.getMethod().getName();
	}

	private static boolean isMod(String name) {
		return name.contains("civilizations");
	}

	private List<String> lines() {
		List<String> lines = new ArrayList<>();
		lines.add(String.format(Locale.ROOT, "%d samples, %.1f%% have a frame of the mod", samples,
			100.0 * modSamples / Math.max(1, samples)));
		table(lines, "samples by thread", threads);
		table(lines, "samples by outermost frame of the mod", entries);
		table(lines, "samples by each frame of the mod", inclusive);
		lines.add("");
		lines.add("waits by outermost frame of the mod, ms");
		waits.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())).limit(ROWS)
			.forEach(row -> lines.add(String.format(Locale.ROOT, "  %8d  %s", row.getValue(), row.getKey())));
		return lines;
	}

	private void table(List<String> lines, String title, Map<String, Integer> counts) {
		lines.add("");
		lines.add(title);
		counts.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.reverseOrder())).limit(ROWS)
			.forEach(row -> lines.add(String.format(Locale.ROOT, "  %5.2f%%  %s",
				100.0 * row.getValue() / Math.max(1, samples), row.getKey().replace("io.github.suhass3106.", ""))));
	}
}
