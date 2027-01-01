package io.github.suhass3106.civilizations.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.network.EdgeView;
import io.github.suhass3106.civilizations.network.RailSyncPayload;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

class RailSyncTest {
	private static RailEdge edge(int id) {
		RailEdge edge = new RailEdge(id, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(100, 64, 0))));
		edge.status = EdgeStatus.BUILDING;
		return edge;
	}

	@Test
	void payloadRoundTrips() {
		RailEdge edge = edge(3);
		edge.builtDistance = 12.5;
		edge.gaps.add(6.0);
		edge.divided = true;
		RailSyncPayload payload = new RailSyncPayload(true, List.of(EdgeView.of(edge)), List.of(7, 9));
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		RailSyncPayload.write(buf, payload);
		assertEquals(payload, RailSyncPayload.read(buf));
		assertEquals(0, buf.readableBytes());
	}

	@Test
	void theClientGetsTheCurveOfEachTrackAndOfEachPlace() {
		RailNetwork network = new RailNetwork();
		RailEdge line = edge(3);
		RailEdge throat = new RailEdge(4, EdgeKind.THROAT, 1, 1, line.segments);
		network.edges.addAll(List.of(line, throat));
		Map<Integer, EdgeView> sent = new HashMap<>();
		RailSync.delta(sent, network);
		line.tracks = 3;
		line.side = -1;
		throat.places = List.of(-2, 0);
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		RailSyncPayload.write(buf, RailSync.delta(sent, network));
		List<RailEdge> received = RailSyncPayload.read(buf).edges().stream().map(EdgeView::edge).toList();
		assertEquals(List.of(line.curves().stream().map(RailSpline::segments).toList(),
			throat.curves().stream().map(RailSpline::segments).toList()),
			received.stream().map(edge -> edge.curves().stream().map(RailSpline::segments).toList()).toList());
	}

	@Test
	void deltaSendsOnlyChangesAndRemovals() {
		RailNetwork network = new RailNetwork();
		RailEdge edge = edge(3);
		network.edges.add(edge);
		Map<Integer, EdgeView> sent = new HashMap<>();
		assertEquals(1, RailSync.delta(sent, network).edges().size());
		edge.builtDistance = 10;
		assertTrue(RailSync.delta(sent, network).edges().isEmpty());
		edge.builtDistance = 17;
		assertEquals(1, RailSync.delta(sent, network).edges().size());
		edge.status = EdgeStatus.BLOCKED;
		assertEquals(1, RailSync.delta(sent, network).edges().size());
		edge.divided = true;
		assertTrue(RailSync.delta(sent, network).edges().getFirst().edge().divided);
		edge.gaps.add(5.0);
		assertEquals(edge.gaps, RailSync.delta(sent, network).edges().getFirst().edge().gaps);
		network.edges.clear();
		assertEquals(List.of(3), RailSync.delta(sent, network).removed());
		assertTrue(sent.isEmpty());
	}
}
