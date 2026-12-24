package io.github.suhass3106.civilizations.sim.military.brain;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.mind.SoldierAction;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class NetworkTest {
	private static final int OUTPUTS = SoldierAction.class.getPermittedSubclasses().length;
	private static final int LARGEST_FILE = 160 * 1024;

	private static byte[] bytes(Network network) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		network.write(new DataOutputStream(bytes));
		return bytes.toByteArray();
	}

	private static Network read(byte[] bytes) throws IOException {
		return Network.read(new DataInputStream(new ByteArrayInputStream(bytes)));
	}

	@Test
	void knownWeightsGiveAKnownResult() {
		Network network = new Network(new int[] {2, 1, 2}, new float[] {0.5F, 1, -1, 0.25F, 2, -1, 3});
		float[] out = new float[2];
		network.run(new float[] {1, 0.5F}, out);
		float hidden = (float) Math.tanh(1);
		assertEquals(0.25F + 2 * hidden, out[0], 1.0E-6F);
		assertEquals(-1 + 3 * hidden, out[1], 1.0E-6F);
	}

	@Test
	void secondRunDoesNotRememberTheFirst() {
		Network network = new Network(new int[] {1, 1}, new float[] {0, 1});
		float[] out = new float[1];
		network.run(new float[] {5}, out);
		network.run(new float[] {2}, out);
		assertEquals(2, out[0]);
	}

	@Test
	void sizeOfLevelFourIsBelow160Kilobytes() throws IOException {
		int[] layers = BrainLevel.PROFESSIONAL.layers(OUTPUTS);
		assertTrue(bytes(new Network(layers, new float[Network.size(layers)])).length < LARGEST_FILE);
	}

	@Test
	void fileGivesTheSameNetwork() throws IOException {
		Network network = new Network(new int[] {2, 1}, new float[] {1, 2, 3});
		Network copy = read(bytes(network));
		assertArrayEquals(network.layers(), copy.layers());
		assertArrayEquals(network.weights(), copy.weights());
	}

	@Test
	void damagedFileIsAnError() throws IOException {
		byte[] good = bytes(new Network(new int[] {2, 1}, new float[] {1, 2, 3}));
		assertThrows(IOException.class, () -> read(Arrays.copyOf(good, good.length - 1)));
		assertThrows(IOException.class, () -> read(new byte[] {1, 0, 1}));
		byte[] noNumber = bytes(new Network(new int[] {1, 1}, new float[] {1, Float.NaN}));
		assertThrows(IOException.class, () -> read(noNumber));
	}

	@Test
	void wrongNumberOfWeightsIsAnError() {
		assertThrows(IllegalArgumentException.class, () -> new Network(new int[] {2, 1}, new float[2]));
	}
}
