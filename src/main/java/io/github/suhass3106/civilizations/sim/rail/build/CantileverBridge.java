package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

public final class CantileverBridge {
	public static final int PIER_SPACING = 28;
	public static final int PEAK_AT_PIER = 12;
	public static final int PEAK_AT_ABUTMENT = 8;
	public static final int POST_EVERY = 4;
	public static final int HAUNCH_DEPTH = 4;
	public static final int MARGIN = BridgeSpan.HALF_WIDTH + 1;

	private CantileverBridge() {
	}

	public enum Role {
		STRUCTURE,
		DECORATION,
		HANGING
	}

	public record Piece(int y, String block, Role role) {
	}

	private static int length(BridgeSpan span) {
		return (int) Math.floor(span.length());
	}

	private static int u(BridgeSpan span, double s) {
		return (int) Math.floor(s - span.sStart());
	}

	public static boolean inCore(BridgeSpan span, double s) {
		int u = u(span, s);
		int length = length(span);
		return length - 2 * MARGIN > 0 && u >= MARGIN && u <= length - MARGIN;
	}

	static List<Integer> supports(BridgeSpan span) {
		int length = length(span);
		int inner = length - 2 * MARGIN;
		int piers = Math.max(0, (int) Math.ceil(inner / (double) PIER_SPACING) - 1);
		List<Integer> result = new ArrayList<>();
		result.add(MARGIN);
		for (int k = 1; k <= piers; k++) {
			result.add(MARGIN + (int) Math.round(k * inner / (double) (piers + 1)));
		}
		result.add(length - MARGIN);
		return result;
	}

	public static List<Piece> pieces(BridgeSpan span, double s, int fromTrack, int deckY, int clearFrom, int ground,
			int floor, int maxPierHeight) {
		if (!inCore(span, s) || fromTrack > BridgeSpan.HALF_WIDTH) {
			return List.of();
		}
		int u = u(span, s);
		List<Integer> supports = supports(span);
		int j = 0;
		while (j + 2 < supports.size() && supports.get(j + 1) <= u) {
			j++;
		}
		int left = supports.get(j);
		int right = supports.get(j + 1);
		boolean nearLeft = u - left <= right - u;
		int nearest = nearLeft ? j : j + 1;
		boolean abutment = nearest == 0 || nearest == supports.size() - 1;
		double t = Math.min(u - left, right - u);
		double reach = (right - left) / 2.0;
		int peak = abutment ? PEAK_AT_ABUTMENT : PEAK_AT_PIER;
		int h = Math.max(1, (int) Math.round(peak * (1 - (t / reach) * (t / reach))));
		boolean post = (u - MARGIN) % POST_EVERY == 0 || (u - MARGIN) % 2 == 0 && h >= 5;

		TreeMap<Integer, Piece> pieces = new TreeMap<>();
		if (fromTrack >= 2) {
			pieces.put(deckY, new Piece(deckY, RailVoxelizer.BRICKS, Role.STRUCTURE));
		}
		if (supports.contains(u)) {
			boolean isAbutment = u == supports.get(0) || u == supports.get(supports.size() - 1);
			int bottom = isAbutment ? ground : Math.max(ground, deckY - maxPierHeight);
			fill(pieces, deckY - 1, bottom);
		} else {
			int depth = Math.min((int) Math.round(HAUNCH_DEPTH * (1 - t / reach)), deckY - 1 - floor);
			fill(pieces, deckY - 1, deckY - depth);
			arch(pieces, span, u, supports, deckY, ground, maxPierHeight);
		}
		if (fromTrack == BridgeSpan.HALF_WIDTH) {
			truss(pieces, deckY, h, post);
		}
		int beam = clearFrom + RailVoxelizer.CLEARANCE;
		if (post && deckY + h >= beam && fromTrack < BridgeSpan.HALF_WIDTH) {
			pieces.put(beam, new Piece(beam, RailVoxelizer.BRICKS, Role.DECORATION));
			if (fromTrack == 0) {
				pieces.put(beam - 1, new Piece(beam - 1, RailVoxelizer.HANGING_LANTERN, Role.HANGING));
			}
		}
		return List.copyOf(pieces.values());
	}

	private static void fill(TreeMap<Integer, Piece> pieces, int top, int bottom) {
		for (int y = top; y >= bottom; y--) {
			pieces.put(y, new Piece(y, RailVoxelizer.BRICKS, Role.STRUCTURE));
		}
	}

	private static void arch(TreeMap<Integer, Piece> pieces, BridgeSpan span, int u, List<Integer> supports,
			int deckY, int ground, int maxPierHeight) {
		if (deckY - ground <= maxPierHeight) {
			return;
		}
		for (int k = 1; k < supports.size() - 1; k++) {
			int pier = supports.get(k);
			if (u == pier - 1 || u == pier + 1) {
				String facing = (u < pier ? span.axis() : span.axis().opposite()).name().toLowerCase(Locale.ROOT);
				String stair = "minecraft:stone_brick_stairs[facing=" + facing + ",half=top]";
				pieces.put(deckY - 1, new Piece(deckY - 1, stair, Role.DECORATION));
			}
		}
	}

	private static void truss(TreeMap<Integer, Piece> pieces, int deckY, int h, boolean post) {
		pieces.put(deckY + h, new Piece(deckY + h, RailVoxelizer.BRICKS, Role.DECORATION));
		if (post) {
			for (int y = deckY + 1; y < deckY + h; y++) {
				pieces.put(y, new Piece(y, RailVoxelizer.WALL, Role.DECORATION));
			}
		} else if (h >= 2) {
			pieces.put(deckY + 1, new Piece(deckY + 1, RailVoxelizer.WALL, Role.DECORATION));
		}
	}
}
