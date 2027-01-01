package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

public final class BranchSite {
	private static final double TURNOUT = 80;

	private final RailNode start;
	private final int startPlace;
	private final RailEdge old;
	private final boolean towardTheStart;
	private final LineCrossings others;
	private final LineCrossings oldLine;

	private BranchSite(RailNetwork network, RailEdge order, RailNode start, RailEdge old, boolean towardTheStart) {
		this.start = start;
		this.startPlace = Gate.placeAt(order, RailEdge.FIRST_TRACK, start.id());
		this.old = old.copy();
		this.towardTheStart = towardTheStart;
		this.others = LineCrossings.without(network, Set.of(order.id, old.id));
		this.oldLine = LineCrossings.only(old);
	}

	public static List<BranchSite> of(RailNetwork network, RailEdge order, Set<Integer> owners) {
		return Stream.of(order.fromNode, order.toNode).flatMap(node -> network.node(node).stream()).flatMap(start -> {
			int end = network.villageOf(start.id() == order.fromNode ? order.toNode : order.fromNode);
			return network.edges.stream().filter(line -> line.id != order.id && line.kind == EdgeKind.MAIN
					&& RailOrders.canGrow(network, line) && owners.contains(line.ownerVillageId))
				.flatMap(line -> Stream.of(true, false).filter(toStart -> leadsTo(network, line, toStart, end, start))
					.map(toStart -> new BranchSite(network, order, start, line, toStart)));
		}).toList();
	}

	private static boolean leadsTo(RailNetwork network, RailEdge line, boolean toStart, int village, RailNode start) {
		int near = network.villageOf(toStart ? line.fromNode : line.toNode);
		int far = network.villageOf(toStart ? line.toNode : line.fromNode);
		return near == village && far != village && far != start.villageId();
	}

	public Optional<FitResult> cheapest(LineBrief direct, SearchLimits limits, ToDoubleFunction<FitResult> cost) {
		return JunctionPlaces.of(old, start.position(), towardTheStart, direct.probe()).stream()
			.flatMap(place -> branchAt(place, direct, limits, cost).stream())
			.min(Comparator.comparingDouble(cost));
	}

	private Optional<FitResult> branchAt(JunctionPlaces.Place place, LineBrief direct, SearchLimits limits,
			ToDoubleFunction<FitResult> cost) {
		LineBrief brief = new LineBrief(Gate.place(start, startPlace), place.end(), direct.probe(), direct.closed(),
			direct.cantileverMinLength(), 1, direct.side(), others, direct.foreign());
		return LineSurvey.survey(brief, limits, cost).fitIfAny()
			.filter(fit -> leavesTheOldLine(new RailSpline(fit.segments()))).map(fit -> joined(fit, place));
	}

	private boolean leavesTheOldLine(RailSpline own) {
		return own.length() > TURNOUT
			&& oldLine.areCrossedSafely(new RailSpline(own.reversed().after(TURNOUT)), List.of(0.0));
	}

	private FitResult joined(FitResult own, JunctionPlaces.Place place) {
		double length = own.length();
		List<CubicBezier3D> track = new ArrayList<>(own.segments());
		track.addAll(JunctionPlaces.sharedTrack(old, place, towardTheStart));
		List<BridgeSpan> bridges = new ArrayList<>(own.bridges());
		old.bridges.stream().filter(span -> towardTheStart ? span.sEnd() < place.s() : span.sStart() > place.s())
			.map(span -> towardTheStart
				? new BridgeSpan(length + place.s() - span.sEnd(), length + place.s() - span.sStart(), span.axis(),
					span.crossCoord(), span.style())
				: new BridgeSpan(length + span.sStart() - place.s(), length + span.sEnd() - place.s(), span.axis(),
					span.crossCoord(), span.style()))
			.sorted(Comparator.comparingDouble(BridgeSpan::sStart)).forEach(bridges::add);
		int end = towardTheStart ? old.fromNode : old.toNode;
		return new FitResult(track, own.work(), bridges, Joined.NONE, Optional.of(new Branch(start.id(), startPlace, end,
			Gate.placeAt(old, RailEdge.FIRST_TRACK, end), length)));
	}

	public boolean isStillSafe(RailNetwork network, int orderId, FitResult fit) {
		RailSpline own = new RailSpline(new RailSpline(fit.segments()).reversed()
			.after(fit.length() - fit.branch().orElseThrow().sharedFrom()));
		return network.edge(old.id).filter(line -> RailOrders.canGrow(network, line) && line.segments.equals(old.segments)).isPresent()
			&& LineCrossings.without(network, Set.of(orderId, old.id)).areCrossedSafely(own, List.of(0.0));
	}
}
