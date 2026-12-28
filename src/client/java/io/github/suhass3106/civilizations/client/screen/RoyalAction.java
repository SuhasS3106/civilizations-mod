package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.screen.RoyalScreen.Section;
import java.util.List;

public enum RoyalAction {
	ORDER_BUILDING("civilizations.realm.order_building"),
	DEPOSIT("civilizations.realm.deposit"),
	CLOSE("civilizations.realm.close");

	private final String key;

	RoyalAction(String key) {
		this.key = key;
	}

	public String key() {
		return key;
	}

	public static List<RoyalAction> forSection(Section section) {
		return switch (section) {
			case REALM -> List.of(ORDER_BUILDING, DEPOSIT, CLOSE);
			case CITIZENS, APPROVAL, RESOURCES -> List.of(ORDER_BUILDING, CLOSE);
			case BUILD, TREASURY, RAIL, DIPLOMACY, MEMBERS, RESEARCH, PLANS, AIR -> List.of(CLOSE);
		};
	}
}
