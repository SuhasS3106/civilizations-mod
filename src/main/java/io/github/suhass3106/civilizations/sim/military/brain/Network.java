package io.github.suhass3106.civilizations.sim.military.brain;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;
import java.util.Arrays;

public final class Network {
	private static final int MOST_LAYERS = 8;
	private static final int WIDEST_LAYER = 1024;

	private final int[] layers;
	private final float[] weights;
	private final float[] now;
	private final float[] next;

	public Network(int[] layers, float[] weights) {
		if (layers.length < 2 || weights.length != size(layers)) {
			throw new IllegalArgumentException("the layers " + Arrays.toString(layers) + " do not need "
				+ weights.length + " weights");
		}
		this.layers = layers.clone();
		this.weights = weights.clone();
		int widest = Arrays.stream(layers).max().orElseThrow();
		now = new float[widest];
		next = new float[widest];
	}

	public static int size(int... layers) {
		int size = 0;
		for (int i = 1; i < layers.length; i++) {
			size += (layers[i - 1] + 1) * layers[i];
		}
		return size;
	}

	public int[] layers() {
		return layers.clone();
	}

	public float[] weights() {
		return weights.clone();
	}

	public void run(float[] in, float[] out) {
		System.arraycopy(in, 0, now, 0, layers[0]);
		int weight = 0;
		for (int layer = 1; layer < layers.length; layer++) {
			boolean hidden = layer < layers.length - 1;
			for (int node = 0; node < layers[layer]; node++) {
				float sum = weights[weight++];
				for (int from = 0; from < layers[layer - 1]; from++) {
					sum += weights[weight++] * now[from];
				}
				next[node] = hidden ? (float) Math.tanh(sum) : sum;
			}
			System.arraycopy(next, 0, now, 0, layers[layer]);
		}
		System.arraycopy(now, 0, out, 0, layers[layers.length - 1]);
	}

	public static Network read(DataInput input) throws IOException {
		int count = input.readUnsignedByte();
		if (count < 2 || count > MOST_LAYERS) {
			throw new IOException("a network cannot have " + count + " layers");
		}
		int[] layers = new int[count];
		for (int i = 0; i < count; i++) {
			layers[i] = input.readUnsignedShort();
			if (layers[i] == 0 || layers[i] > WIDEST_LAYER) {
				throw new IOException("a layer cannot have " + layers[i] + " nodes");
			}
		}
		float[] weights = new float[size(layers)];
		for (int i = 0; i < weights.length; i++) {
			weights[i] = input.readFloat();
			if (!Float.isFinite(weights[i])) {
				throw new IOException("the weight " + i + " is not a number");
			}
		}
		return new Network(layers, weights);
	}

	public void write(DataOutput output) throws IOException {
		output.writeByte(layers.length);
		for (int layer : layers) {
			output.writeShort(layer);
		}
		for (float weight : weights) {
			output.writeFloat(weight);
		}
	}
}
