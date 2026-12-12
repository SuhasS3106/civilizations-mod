package io.github.suhass3106.civilizations.sim;

public enum Mood {
	HAPPY,
	CONTENT,
	UNHAPPY,
	ANGRY;

	public static Mood of(Citizen citizen, Village village, SimConfig config) {
		if (citizen.striking) {
			return ANGRY;
		}
		double score = village.approval.value();
		if (citizen.homeBuildingId == null) {
			score -= config.moodHomelessPenalty();
		}
		if (citizen.livingAdult() && citizen.job == Job.IDLE) {
			score -= config.moodIdlePenalty();
		}
		if (hungry(village, config)) {
			score -= config.moodHungryPenalty();
		}
		if (score >= config.moodHappyThreshold()) {
			return HAPPY;
		}
		if (score >= config.strikeThreshold()) {
			return CONTENT;
		}
		return score >= config.emigrationThreshold() ? UNHAPPY : ANGRY;
	}

	private static boolean hungry(Village village, SimConfig config) {
		return village.food == 0
			&& DailyStep.foodProduction(village, config) <= DailyStep.foodConsumption(village, config);
	}
}
