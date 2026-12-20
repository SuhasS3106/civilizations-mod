package io.github.suhass3106.civilizations.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record ApprovalBreakdown(List<Line> factors, List<EventLine> events) {
	public record Line(String key, double contribution, double max, boolean positive) {
	}

	public record EventLine(String key, double current) {
	}

	public static ApprovalBreakdown of(Approval approval, SimConfig config) {
		SimConfig.ApprovalWeights w = config.approvalWeights();
		Map<String, Double> weights = Map.of(
			"food", w.food(), "beds", w.beds(), "employment", w.employment(), "tax", w.tax(),
			"services", w.services(), "events", w.events());
		Map<String, Double> stored = approval.factors();
		List<Line> lines = new ArrayList<>();
		for (String key : List.of("food", "beds", "employment", "tax", "services", "events")) {
			Double contribution = stored.get(key);
			if (contribution != null) {
				double max = weights.get(key);
				lines.add(new Line(key, contribution, max, contribution >= max / 2));
			}
		}
		List<EventLine> eventLines = approval.events().entrySet().stream()
			.map(e -> new EventLine(e.getKey(), e.getValue().current()))
			.toList();
		return new ApprovalBreakdown(List.copyOf(lines), eventLines);
	}
}
