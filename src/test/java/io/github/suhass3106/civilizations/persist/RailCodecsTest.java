package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNetworkTest;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

class RailCodecsTest {
	private static <O> RailNetwork roundTrip(DynamicOps<O> ops, RailNetwork network) {
		O encoded = RailCodecs.NETWORK.encodeStart(ops, network).getOrThrow();
		return RailCodecs.NETWORK.parse(ops, encoded).getOrThrow();
	}

	private static CivWorldState parseEmpty() {
		return StateCodecs.STATE.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"schemaVersion\":1}")).getOrThrow();
	}

	@Test
	void networkRoundTripsInJson() {
		RailNetwork n = RailNetworkTest.sample();
		assertEquals(n, roundTrip(JsonOps.INSTANCE, n));
	}

	@Test
	void networkRoundTripsInNbt() {
		RailNetwork n = RailNetworkTest.sample();
		assertEquals(n, roundTrip(NbtOps.INSTANCE, n));
	}

	@Test
	void oldSaveWithoutRailLoadsEmptyNetwork() {
		CivWorldState s = parseEmpty();
		assertTrue(s.rail.nodes.isEmpty());
		assertTrue(s.rail.edges.isEmpty());
		assertEquals(1, s.rail.nextId);
	}

	@Test
	void twoDefaultStatesDoNotShareANetwork() {
		CivWorldState a = parseEmpty();
		CivWorldState b = parseEmpty();
		a.rail.newId();
		assertEquals(1, b.rail.nextId);
	}
}
