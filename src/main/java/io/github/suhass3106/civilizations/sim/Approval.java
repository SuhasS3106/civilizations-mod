package io.github.suhass3106.civilizations.sim;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class Approval {
	public record Event(double amount, int daysLeft, int totalDays) {
		public double current() {
			return amount * daysLeft / totalDays;
		}
	}

	private double value = 50;
	private final TreeMap<String, Double> factors = new TreeMap<>();
	private final TreeMap<String, Event> events = new TreeMap<>();

	public double value() {
		return value;
	}

	public void set(double newValue) {
		value = Math.clamp(newValue, 0, 100);
	}

	public Map<String, Double> factors() {
		return Map.copyOf(factors);
	}

	public Map<String, Event> events() {
		return Map.copyOf(events);
	}

	public static Approval restore(double value, Map<String, Double> factors, Map<String, Event> events) {
		Approval a = new Approval();
		a.value = value;
		a.factors.putAll(factors);
		a.events.putAll(events);
		return a;
	}

	public void addEvent(String key, double amount, SimConfig config) {
		int days = Math.max(1, config.eventDecayDays());
		events.put(key, new Event(amount, days, days));
	}

	public void decayEvents() {
		TreeMap<String, Event> next = new TreeMap<>();
		events.forEach((key, e) -> {
			if (e.daysLeft() > 1) {
				next.put(key, new Event(e.amount(), e.daysLeft() - 1, e.totalDays()));
			}
		});
		events.clear();
		events.putAll(next);
	}

	public double target(Village village, SimConfig config) {
		return target(village, config, false, 0);
	}

	public double target(Village village, SimConfig config, boolean playerRuled, long daysSinceCrown) {
		return target(village, config, playerRuled, daysSinceCrown, false);
	}

	public double target(Village village, SimConfig config, boolean playerRuled, long daysSinceCrown,
			boolean railToAnother) {
		SimConfig.ApprovalWeights w = config.approvalWeights();
		long living = village.citizens.stream().filter(c -> !c.dead).count();
		long adults = village.citizens.stream().filter(Citizen::livingAdult).count();
		long employed = village.citizens.stream().filter(c -> c.livingAdult() && c.employed()).count();
		int beds = village.buildings.stream().mapToInt(Building::beds).sum();

		boolean fed = DailyStep.foodProduction(village, config) > DailyStep.foodConsumption(village, config)
			|| village.food > 0;
		double food = fed ? 1 : 0;
		double bedScore = living == 0 ? 1 : Math.min(1, (double) beds / living);
		double employment = adults == 0 ? 1 : (double) employed / adults;
		double tax = 1 - Taxes.rate(village) / Taxes.MAX_TAX_RATE;
		double eventSum = events.values().stream().mapToDouble(Event::current).sum();
		double eventScore = Math.clamp(0.5 + eventSum / 100, 0, 1);

		factors.clear();
		factors.put("food", food * w.food());
		factors.put("beds", bedScore * w.beds());
		factors.put("employment", employment * w.employment());
		factors.put("tax", tax * w.tax());
		double services = PublicServices.score(
			PublicServices.expected(village, playerRuled, daysSinceCrown),
			PublicServices.missing(village, config, playerRuled, daysSinceCrown, railToAnother));
		factors.put("services", services * w.services());
		factors.put("events", eventScore * w.events());
		return Math.clamp(factors.values().stream().mapToDouble(Double::doubleValue).sum(), 0, 100);
	}

	public void drift(double target, SimConfig config) {
		double step = config.approvalDriftPerStep();
		if (Math.abs(target - value) <= step) {
			value = target;
		} else {
			value += Math.signum(target - value) * step;
		}
	}

	public Approval copy() {
		Approval a = new Approval();
		a.value = value;
		a.factors.putAll(factors);
		a.events.putAll(events);
		return a;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Approval a && value == a.value && factors.equals(a.factors) && events.equals(a.events);
	}

	@Override
	public int hashCode() {
		return Objects.hash(value, factors, events);
	}
}
