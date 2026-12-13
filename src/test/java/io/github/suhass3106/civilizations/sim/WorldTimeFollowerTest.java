package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class WorldTimeFollowerTest {
	@Test
	void followsTheClockWhileItAdvances() {
		WorldTimeFollower follower = new WorldTimeFollower();
		assertEquals(1000, follower.follow(1000, true, 1));
		assertEquals(1001, follower.follow(1001, true, 2));
		assertEquals(25001, follower.follow(25001, true, 3));
	}

	@Test
	void countsServerTicksWhileTheClockIsStopped() {
		WorldTimeFollower follower = new WorldTimeFollower();
		follower.follow(1000, true, 1);
		assertEquals(1001, follower.follow(1000, false, 2));
		assertEquals(1002, follower.follow(1000, false, 3));
		assertEquals(1003, follower.follow(1000, false, 4));
	}

	@Test
	void sameServerTickGivesTheSameTimeWhileTheClockIsStopped() {
		WorldTimeFollower follower = new WorldTimeFollower();
		follower.follow(1000, true, 1);
		assertEquals(1001, follower.follow(1000, false, 2));
		assertEquals(1001, follower.follow(1000, false, 2));
	}

	@Test
	void resumingContinuesFromTheStoppedTime() {
		WorldTimeFollower follower = new WorldTimeFollower();
		follower.follow(1000, true, 1);
		follower.follow(1000, false, 2);
		follower.follow(1000, false, 3);
		assertEquals(1002, follower.follow(1000, true, 4));
		assertEquals(1003, follower.follow(1001, true, 5));
	}
}
