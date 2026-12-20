package io.github.suhass3106.civilizations.citizen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.sim.Job;
import org.junit.jupiter.api.Test;

class CitizenScheduleTest {
	@Test
	void nightIsSleep() {
		assertEquals(Activity.SLEEP, CitizenSchedule.activity(13000, Job.BUILDER, false, false, false));
	}

	@Test
	void taskBeatsSleep() {
		assertEquals(Activity.WORK, CitizenSchedule.activity(13000, Job.BUILDER, false, false, true));
	}

	@Test
	void strikerNeverWorks() {
		assertEquals(Activity.IDLE, CitizenSchedule.activity(3000, Job.BUILDER, false, true, false));
	}

	@Test
	void childNeverWorks() {
		assertEquals(Activity.IDLE, CitizenSchedule.activity(3000, Job.IDLE, true, false, false));
	}

	@Test
	void morningWork() {
		assertEquals(Activity.WORK, CitizenSchedule.activity(2000, Job.FARMER, false, false, false));
		assertEquals(Activity.IDLE, CitizenSchedule.activity(9000, Job.FARMER, false, false, false));
	}

	@Test
	void dayTimeWrapsAfterManyDays() {
		assertEquals(Activity.SLEEP, CitizenSchedule.activity(24000L * 5 + 13000, Job.BUILDER, false, false, false));
	}

	@Test
	void staffWorkUntilEvening() {
		assertEquals(Activity.WORK, CitizenSchedule.activity(2000, Job.STAFF, false, false, false));
		assertEquals(Activity.WORK, CitizenSchedule.activity(10000, Job.STAFF, false, false, false));
		assertEquals(Activity.SLEEP, CitizenSchedule.activity(12000, Job.STAFF, false, false, false));
		assertEquals(Activity.IDLE, CitizenSchedule.activity(1000, Job.STAFF, false, false, false));
	}

	@Test
	void halfGuardsSleepDayAndHalfNight() {
		assertEquals(Activity.WORK, CitizenSchedule.activity(3000, Job.GUARD, false, false, false, 2));
		assertEquals(Activity.SLEEP, CitizenSchedule.activity(15000, Job.GUARD, false, false, false, 2));
		assertEquals(Activity.SLEEP, CitizenSchedule.activity(3000, Job.GUARD, false, false, false, 1));
		assertEquals(Activity.WORK, CitizenSchedule.activity(15000, Job.GUARD, false, false, false, 1));
	}
}
