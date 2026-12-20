package io.github.suhass3106.civilizations.sim;

public final class DailyAccount {
	private DailyAccount() {
	}

	public static DayAccount compute(Village village, SimConfig config, long day) {
		return compute(village, village.treasury.balance(), config, day);
	}

	public static DayAccount compute(Village village, long treasuryBalance, SimConfig config, long day) {
		long taxes = Taxes.daily(village, config);
		long levy = config.tradeLevyPerTrader() * DailyStep.count(village, Job.TRADER);
		long employed = village.citizens.stream().filter(c -> c.livingAdult() && c.employed()).count();
		long wagesOwed = employed * config.wagePerEmployed();
		long upkeepOwed = village.buildings.size() * config.upkeepPerBuilding();
		long available = saturatingAdd(treasuryBalance, saturatingAdd(taxes, levy));
		long paid = Math.min(saturatingAdd(wagesOwed, upkeepOwed), available);
		return new DayAccount(day, taxes, levy, wagesOwed, upkeepOwed, paid,
			DailyStep.foodProduction(village, config), DailyStep.foodConsumption(village, config));
	}

	private static long saturatingAdd(long a, long b) {
		return a > Long.MAX_VALUE - b ? Long.MAX_VALUE : a + b;
	}
}
