package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.GroundShape;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

final class CoastChecks {
	private static final int SEARCH_RADIUS = 4000;
	private static final int COASTS = 2;
	private static final int MAX_HOLLOW_COLUMNS = 130;
	private static final int SCAN_STEP = 16;
	private static final int MIDDLE_OF_BLEND = GroundShape.REACH / 2;
	private static final int RADIUS = 40;

	private record Coast(SettlementSite site, int x, int z) {
		double offMiddle() {
			return Math.abs(site.pad().distance(x, z) - MIDDLE_OF_BLEND);
		}
	}

	private interface ColumnCheck {
		void check(CheckContext context, int x, int z, Problems problems);
	}

	private CoastChecks() {
	}

	static void register() {
		onCoasts("raisedSeabedIsSolid", ChunkStatus.NOISE, MAX_HOLLOW_COLUMNS, CoastChecks::raisedSeabedIsSolid);
		onCoasts("seaIsFullNearASettlement", ChunkStatus.FULL, 0, CoastChecks::seaIsFull);
	}

	private static void onCoasts(String name, ChunkStatus status, int allowed, ColumnCheck check) {
		WorldgenCheck.register(name, context -> {
			WorldPlan plan = WorldPlan.of(context.level()).orElseThrow();
			List<Coast> coasts = coasts(plan);
			if (coasts.isEmpty()) {
				context.note("no settlement near a sea");
			}
			for (Coast coast : coasts) {
				List<ChunkPos> chunks = CheckContext.chunks(coast.x(), coast.z(), RADIUS);
				context.generate(context.level(), chunks, status);
				context.generate(context.natural(), chunks, ChunkStatus.NOISE);
				Problems problems = new Problems();
				for (int x = coast.x() - RADIUS; x <= coast.x() + RADIUS; x++) {
					for (int z = coast.z() - RADIUS; z <= coast.z() + RADIUS; z++) {
						if (plan.sampler().land(x, z) == Land.OCEAN) {
							check.check(context, x, z, problems);
						}
					}
				}
				if (problems.count() > allowed) {
					problems.report(context, coast.toString());
				} else {
					context.note(coast + " has " + problems.count() + " problems of " + allowed + " permitted");
				}
			}
		});
	}

	private static List<Coast> coasts(WorldPlan plan) {
		List<Coast> coasts = new ArrayList<>();
		for (SettlementSite site : plan.sites().near(0, 0, SEARCH_RADIUS)) {
			coast(site, plan.sampler()).ifPresent(coasts::add);
		}
		return coasts.stream().sorted(Comparator.comparingDouble(Coast::offMiddle)).limit(COASTS).toList();
	}

	private static Optional<Coast> coast(SettlementSite site, WorldSampler sampler) {
		GroundPad pad = site.pad();
		int reach = pad.halfX() + GroundShape.REACH;
		return IntStream.iterate(-reach, dx -> dx <= reach, dx -> dx + SCAN_STEP).boxed()
			.flatMap(dx -> IntStream.iterate(-reach, dz -> dz <= reach, dz -> dz + SCAN_STEP)
				.mapToObj(dz -> new Coast(site, site.x() + dx, site.z() + dz)))
			.filter(coast -> sampler.land(coast.x(), coast.z()) == Land.OCEAN)
			.filter(coast -> pad.distance(coast.x(), coast.z()) < GroundShape.REACH)
			.min(Comparator.comparingDouble(Coast::offMiddle));
	}

	private static void seaIsFull(CheckContext context, int x, int z, Problems problems) {
		ServerLevel level = context.level();
		int seaTop = level.getSeaLevel() - 1;
		int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
		for (int y = floor; y <= seaTop; y++) {
			BlockPos pos = new BlockPos(x, y, z);
			if (level.getBlockState(pos).isAir()) {
				problems.accept("air under the sea level at " + pos.toShortString() + " above the floor " + floor);
				return;
			}
		}
	}

	private static ChunkAccess beforeCarvers(ServerLevel level, int x, int z) {
		return level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z), ChunkStatus.NOISE);
	}

	private static void raisedSeabedIsSolid(CheckContext context, int x, int z, Problems problems) {
		ChunkAccess chunk = beforeCarvers(context.level(), x, z);
		int top = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
		int naturalTop = beforeCarvers(context.natural(), x, z).getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
		for (int y = naturalTop + 1; y < top; y++) {
			BlockPos pos = new BlockPos(x, y, z);
			BlockState state = chunk.getBlockState(pos);
			if (state.isAir() || !state.getFluidState().isEmpty()) {
				problems.accept(state + " at " + pos.toShortString() + " between the floors " + naturalTop + " and " + top);
				return;
			}
		}
	}
}
