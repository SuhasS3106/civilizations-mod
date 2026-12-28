package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.rail.RailTrack;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class DeckGround implements MotionGround {
	public static final double BELOW_TOLERANCE = 1.0;

	public record Deck(int craftId, CraftShape shape, CraftMotion hull) {
		public FlightDeck flightDeck() {
			return shape.deck().orElseThrow();
		}

		public double surfaceY() {
			return hull.position().y() + flightDeck().height();
		}

		public DeckSpot local(double x, double z) {
			return DeckSpot.at(new Vec3d(x, hull.position().y(), z), hull.position(), hull.yaw());
		}

		public boolean contains(double x, double z) {
			return shape.deck().filter(d -> d.contains(local(x, z), shape.length())).isPresent();
		}
	}

	private final MotionGround base;
	private final List<Deck> decks;
	private final double referenceY;

	public DeckGround(MotionGround base, List<Deck> decks) {
		this(base, decks, Double.NaN);
	}

	public DeckGround(MotionGround base, List<Deck> decks, double referenceY) {
		this.base = base;
		this.decks = List.copyOf(decks);
		this.referenceY = referenceY;
	}

	public Optional<Deck> deckAt(Vec3d place) {
		Deck best = null;
		double bestY = Double.NEGATIVE_INFINITY;
		for (Deck deck : decks) {
			if (deck.shape().deck().isEmpty() || !deck.contains(place.x(), place.z())) {
				continue;
			}
			double y = deck.surfaceY();
			if (place.y() >= y - BELOW_TOLERANCE && y > bestY) {
				best = deck;
				bestY = y;
			}
		}
		return Optional.ofNullable(best);
	}

	@Override
	public double height(double x, double z) {
		double height = base.height(x, z);
		for (Deck deck : decks) {
			if (deck.shape().deck().isEmpty() || !deck.contains(x, z)) {
				continue;
			}
			double y = deck.surfaceY();
			if (Double.isNaN(referenceY) || referenceY >= y - BELOW_TOLERANCE) {
				height = Math.max(height, y);
			}
		}
		return height;
	}

	@Override
	public double waterDepth(double x, double z) {
		for (Deck deck : decks) {
			if (deck.shape().deck().isPresent() && deck.contains(x, z)
					&& (Double.isNaN(referenceY) || referenceY >= deck.surfaceY() - BELOW_TOLERANCE)) {
				return 0;
			}
		}
		return base.waterDepth(x, z);
	}

	@Override
	public boolean ready(int chunkX, int chunkZ) {
		return base.ready(chunkX, chunkZ);
	}

	@Override
	public RailTrack rails() {
		return base.rails();
	}
}
