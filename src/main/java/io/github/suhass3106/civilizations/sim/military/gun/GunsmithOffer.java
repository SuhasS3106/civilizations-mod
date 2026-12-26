package io.github.suhass3106.civilizations.sim.military.gun;

import java.util.Map;

public record GunsmithOffer(Kind kind, String item, int count, int price, int level, int uses,
		Map<String, String> attachments, String topic) {
	public enum Kind {
		GOODS,
		GUN,
		ORDER
	}

	public GunsmithOffer {
		attachments = Map.copyOf(attachments);
		topic = topic == null ? "" : topic;
	}

	public GunsmithOffer(Kind kind, String item, int count, int price, int level, int uses,
			Map<String, String> attachments) {
		this(kind, item, count, price, level, uses, attachments, "");
	}

	public GunBuild build() {
		return new GunBuild(item, "", "", attachments, GunBuild.NO_COLOUR, "", "", 0);
	}
}
