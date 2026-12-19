package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

final class PadSites {
	enum Role { HILLS, MOUNTAIN, RIVER, CAVE, WARM_UP, AREA_1, AREA_2 }

	private static final int HALF = 40;
	private static final int FIRST_RADIUS = 1024;
	private static final int LAST_RADIUS = 12288;
	private static final int STEP = 160;
	private static final int SPACING = 640;
	private static final int[] OFFSETS = {-HALF, 0, HALF};

	private final ServerLevel level;
	private final RandomState state;
	private final NoiseBasedChunkGenerator generator;
	private final PlannedLevel natural;
	private final Map<Role, GroundPad> pads = new EnumMap<>(Role.class);

	private PadSites(ServerLevel level) {
		this.level = level;
		this.state = level.getChunkSource().randomState();
		this.generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
		this.natural = new PlannedLevel(GroundPlan.NONE, generator, level, state);
	}

	static Map<Role, GroundPad> plan(ServerLevel level) {
		PadSites sites = new PadSites(level);
		sites.search();
		Collection<GroundPad> found = sites.pads.values();
		new PlannedLevel(GroundPlan.of(List.copyOf(found)), sites.generator, level, sites.state).attach();
		return sites.pads;
	}

	private void search() {
		for (int radius = FIRST_RADIUS; radius <= LAST_RADIUS; radius += STEP) {
			for (int along = -radius; along < radius; along += STEP) {
				consider(along, -radius);
				consider(radius, along);
				consider(-along, radius);
				consider(-radius, -along);
				if (pads.size() == Role.values().length) {
					return;
				}
			}
		}
	}

	private void consider(int x, int z) {
		if (pads.values().stream().anyMatch(pad -> pad.distance(x, z) < SPACING)) {
			return;
		}
		for (Role role : Role.values()) {
			if (!pads.containsKey(role)) {
				Optional<GroundPad> pad = padFor(role, x, z);
				if (pad.isPresent()) {
					pads.put(role, pad.get());
					return;
				}
			}
		}
	}

	private Optional<GroundPad> padFor(Role role, int x, int z) {
		if (role == Role.RIVER) {
			return isRiverBank(x, z) ? Optional.of(pad(x, z, Math.max(64, natural.naturalY(x, z)))) : Optional.empty();
		}
		if (!isGrassy(x, z)) {
			return Optional.empty();
		}
		int centre = natural.naturalY(x, z);
		int[] heights = samples(x, z).stream().mapToInt(at -> natural.naturalY(at[0], at[1])).sorted().toArray();
		int median = heights[heights.length / 2];
		boolean fits = switch (role) {
			case HILLS -> heights[0] >= 63 && heights[heights.length - 1] - heights[0] >= 20;
			case MOUNTAIN -> centre >= 105;
			case CAVE -> hasCave(x, z, median);
			default -> heights[0] >= 63;
		};
		return fits ? Optional.of(pad(x, z, role == Role.MOUNTAIN ? centre - 32 : median)) : Optional.empty();
	}

	private static GroundPad pad(int x, int z, int surfaceY) {
		return new GroundPad(x, z, HALF, HALF, surfaceY);
	}

	private boolean isRiverBank(int x, int z) {
		return isGrassy(biome(x, z)) && samples(x, z).stream().anyMatch(at -> biome(at[0], at[1]).is(BiomeTags.IS_RIVER))
			&& samples(x, z).stream().noneMatch(at -> biome(at[0], at[1]).is(BiomeTags.IS_OCEAN))
			&& natural.naturalY(x, z) <= 68;
	}

	private boolean isGrassy(int x, int z) {
		return isGrassy(biome(x, z)) && samples(x, z).stream().allMatch(at -> isGrassy(biome(at[0], at[1])));
	}

	private static boolean isGrassy(Holder<Biome> biome) {
		return biome.is(BiomeTags.IS_FOREST) && !biome.is(Biomes.GROVE) || biome.is(BiomeTags.IS_TAIGA) || biome.is(Biomes.PLAINS)
			|| biome.is(Biomes.MEADOW) || biome.is(Biomes.CHERRY_GROVE);
	}

	private Holder<Biome> biome(int x, int z) {
		return level.getUncachedNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(320), QuartPos.fromBlock(z));
	}

	private boolean hasCave(int x, int z, int surfaceY) {
		return samples(x, z).stream().filter(at -> {
			NoiseColumn column = generator.getBaseColumn(at[0], at[1], level, state);
			return IntStream.rangeClosed(surfaceY - 10, surfaceY - 1)
				.anyMatch(y -> y < natural.naturalY(at[0], at[1]) - 2 && column.getBlock(y).isAir());
		}).count() >= 2;
	}

	private static List<int[]> samples(int x, int z) {
		List<int[]> samples = new ArrayList<>();
		for (int dx : OFFSETS) {
			for (int dz : OFFSETS) {
				samples.add(new int[] {x + dx, z + dz});
			}
		}
		return samples;
	}
}
