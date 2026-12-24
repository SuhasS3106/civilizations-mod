package io.github.suhass3106.civilizations.world;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.MultipleTestTracker;

public final class RetryTracking implements GameTestListener {
	private static final int FIRST_DISTANCE = 4096;
	private static final int SPACING = 1024;

	private final MultipleTestTracker tracker;
	private final BlockPos origin;
	private int retries;

	public RetryTracking(MultipleTestTracker tracker, BlockPos origin) {
		this.tracker = tracker;
		this.origin = origin;
	}

	@Override
	public void testStructureLoaded(GameTestInfo info) {
	}

	@Override
	public void testPassed(GameTestInfo info, GameTestRunner runner) {
	}

	@Override
	public void testFailed(GameTestInfo info, GameTestRunner runner) {
	}

	@Override
	public void testAddedForRerun(GameTestInfo original, GameTestInfo copy, GameTestRunner runner) {
		LogUtils.getLogger().warn("TESTRETRY {}: {}", original.id(), String.valueOf(original.getError()));
		copy.setTestBlockPos(emptyArea());
		tracker.remove(original);
		tracker.addTestToTrack(copy);
	}

	private BlockPos emptyArea() {
		return origin.offset(FIRST_DISTANCE + SPACING * retries++, 0, 0);
	}
}
