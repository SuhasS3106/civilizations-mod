package io.github.suhass3106.civilizations.military.news;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.network.TelegraphWires;
import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class WireSpanTest {
	private static final WireSpan SPAN = new WireSpan(new BlockPos(0, 64, 0), new BlockPos(0, 68, 16), true);

	@Test
	void fourWiresGoFromInsulatorToInsulator() {
		List<List<Vec3>> wires = SPAN.wires();
		assertEquals(4, wires.size());
		assertEquals(new Vec3(-0.5, 70.95, 0.5), wires.getFirst().getFirst());
		assertEquals(new Vec3(1.5, 76.95, 16.5), wires.getLast().getLast());
	}

	@Test
	void aWireHangsLowerThanTheStraightLine() {
		List<Vec3> wire = SPAN.wires().getFirst();
		double straight = (wire.getFirst().y + wire.getLast().y) / 2;
		assertTrue(wire.get(WireSpan.PIECES / 2).y < straight);
	}

	@Test
	void aSpanIsNearWhenOneOfItsPolesIsNear() {
		assertTrue(SPAN.isNear(new Vec3(0, 68, 30), 20));
		assertFalse(SPAN.isNear(new Vec3(0, 68, 60), 20));
	}

	@Test
	void wiresGoThroughTheNetworkWithoutChange() {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
		TelegraphWires wires = new TelegraphWires(List.of(SPAN));
		TelegraphWires.CODEC.encode(buf, wires);
		assertEquals(wires, TelegraphWires.CODEC.decode(buf));
		assertEquals(0, buf.readableBytes());
	}
}
