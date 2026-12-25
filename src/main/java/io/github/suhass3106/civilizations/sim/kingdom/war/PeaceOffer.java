package io.github.suhass3106.civilizations.sim.kingdom.war;

import java.util.List;

public record PeaceOffer(int warId, int from, int to, int giver, List<Term> terms) {
	public enum Kind {
		LAND,
		CROWNS,
		GOODS,
		WEAPON_LIMIT
	}

	public record Term(Kind kind, int villageId, String good, long amount, int days) {
		public static Term land(int villageId) {
			return new Term(Kind.LAND, villageId, "", 0, 0);
		}

		public static Term crowns(long amount) {
			return new Term(Kind.CROWNS, 0, "", amount, 0);
		}

		public static Term goods(String good, int amount, int days) {
			return new Term(Kind.GOODS, 0, good, amount, days);
		}

		public static Term weaponLimit() {
			return new Term(Kind.WEAPON_LIMIT, 0, "", 0, Peace.WEAPON_LIMIT_DAYS);
		}
	}

	public PeaceOffer {
		terms = List.copyOf(terms);
	}

	public static PeaceOffer white(int warId, int from, int to) {
		return new PeaceOffer(warId, from, to, from, List.of());
	}

	public int receiver() {
		return giver == from ? to : from;
	}
}
