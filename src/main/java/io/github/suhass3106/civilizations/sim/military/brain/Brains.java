package io.github.suhass3106.civilizations.sim.military.brain;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.mind.Senses;
import io.github.suhass3106.civilizations.sim.research.Research;
import java.util.EnumMap;
import java.util.Map;

public final class Brains {
	public static final String PROFESSIONAL_TOPIC = "professional_soldiers";
	public static final double DRILLED_EXPERIENCE = 35;
	public static final double VETERAN_EXPERIENCE = 70;
	public static final int OUTPUTS = Choice.values().length;
	private static final Map<BrainLevel, Network> NETWORKS = new EnumMap<>(BrainLevel.class);

	public enum Choice {
		ADVANCE,
		HOLD,
		TAKE_COVER,
		FLANK,
		RETREAT
	}

	private Brains() {
	}

	public static BrainLevel level(Squad squad) {
		double mean = squad.members.stream().mapToDouble(soldier -> soldier.experience).average().orElse(0);
		if (mean >= VETERAN_EXPERIENCE) {
			return BrainLevel.VETERAN;
		}
		if (mean >= DRILLED_EXPERIENCE) {
			return BrainLevel.DRILLED;
		}
		return BrainLevel.MILITIA;
	}

	public static BrainLevel level(CivWorldState state, Squad squad) {
		BrainLevel base = level(squad);
		boolean professional = Armies.ofSquad(state, squad.id)
			.flatMap(army -> Kingdoms.byId(state, army.kingdomId))
			.filter(kingdom -> Research.has(state, kingdom, PROFESSIONAL_TOPIC))
			.isPresent();
		if (professional) {
			return switch (base) {
				case MILITIA -> BrainLevel.DRILLED;
				case DRILLED -> BrainLevel.VETERAN;
				case VETERAN, PROFESSIONAL -> BrainLevel.PROFESSIONAL;
			};
		}
		return base;
	}

	public static BrainLevel level(CivWorldState state, Army army, Squad squad) {
		BrainLevel base = level(squad);
		boolean professional = Kingdoms.byId(state, army.kingdomId)
			.filter(kingdom -> Research.has(state, kingdom, PROFESSIONAL_TOPIC))
			.isPresent();
		if (professional) {
			return switch (base) {
				case MILITIA -> BrainLevel.DRILLED;
				case DRILLED -> BrainLevel.VETERAN;
				case VETERAN, PROFESSIONAL -> BrainLevel.PROFESSIONAL;
			};
		}
		return base;
	}

	public static double accuracyFactor(BrainLevel level) {
		return switch (level) {
			case MILITIA -> 1.0;
			case DRILLED -> 1.06;
			case VETERAN -> 1.12;
			case PROFESSIONAL -> 1.18;
		};
	}

	public static double fearFactor(BrainLevel level) {
		return switch (level) {
			case MILITIA -> 1.0;
			case DRILLED -> 0.94;
			case VETERAN -> 0.88;
			case PROFESSIONAL -> 0.80;
		};
	}

	public static double suppressionFactor(BrainLevel level) {
		return switch (level) {
			case MILITIA -> 1.0;
			case DRILLED -> 0.90;
			case VETERAN -> 0.80;
			case PROFESSIONAL -> 0.70;
		};
	}

	public static synchronized Network network(BrainLevel level) {
		return NETWORKS.computeIfAbsent(level, Brains::buildNetwork);
	}

	public static Choice choose(BrainLevel level, Senses senses) {
		return choose(level, senses.inputs());
	}

	public static Choice choose(BrainLevel level, double[] raw) {
		float[] in = new float[BrainLevel.INPUTS];
		for (int i = 0; i < Math.min(raw.length, in.length); i++) {
			in[i] = (float) raw[i];
		}
		float[] out = new float[OUTPUTS];
		Network net = network(level);
		synchronized (net) {
			net.run(in, out);
		}
		int best = 0;
		for (int i = 1; i < out.length; i++) {
			if (out[i] > out[best]) {
				best = i;
			}
		}
		return Choice.values()[best];
	}

	private static Network buildNetwork(BrainLevel level) {
		int[] layers = level.layers(OUTPUTS);
		float[] weights = new float[Network.size(layers)];
		int tier = level.ordinal() + 1;
		int offset = 0;
		for (int layer = 1; layer < layers.length; layer++) {
			int prev = layers[layer - 1];
			int curr = layers[layer];
			boolean last = layer == layers.length - 1;
			for (int node = 0; node < curr; node++) {
				weights[offset++] = last ? biasFor(node, tier) : 0.02F * tier;
				for (int from = 0; from < prev; from++) {
					weights[offset++] = weightFor(layer, node, from, tier, last);
				}
			}
		}
		return new Network(layers, weights);
	}

	private static float biasFor(int choice, int tier) {
		return switch (choice) {
			case 0 -> 0.10F * tier;
			case 1 -> 0.08F * tier;
			case 2 -> 0.05F * tier;
			case 3 -> 0.04F * (tier - 1);
			default -> -0.15F * tier;
		};
	}

	private static float weightFor(int layer, int node, int from, int tier, boolean last) {
		if (layer == 1) {
			if (node % OUTPUTS == 0 && (from == 0 || from == 9)) {
				return 0.35F * tier;
			}
			if (node % OUTPUTS == 1 && (from == 8 || from == 44)) {
				return 0.35F * tier;
			}
			if (node % OUTPUTS == 2 && (from == 7 || from == 40)) {
				return 0.45F * tier;
			}
			if (node % OUTPUTS == 3 && (from == 46 || from == 4)) {
				return 0.30F * tier;
			}
			if (node % OUTPUTS == 4 && from == 10) {
				return 0.50F;
			}
			return ((node + from) % 7 == 0) ? 0.02F : -0.01F;
		}
		if (last) {
			return (from % OUTPUTS == node) ? 0.25F : 0.0F;
		}
		return (from % OUTPUTS == node % OUTPUTS) ? 0.15F : 0.0F;
	}
}
