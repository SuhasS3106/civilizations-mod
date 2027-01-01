package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.construction.BlockApplier;
import io.github.suhass3106.civilizations.realm.Notifications;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailMaintenance;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.ChunkIndex;
import io.github.suhass3106.civilizations.sim.rail.build.RailProgress;
import io.github.suhass3106.civilizations.sim.rail.build.RailTerrain;
import io.github.suhass3106.civilizations.sim.rail.build.RailVoxelizer;
import io.github.suhass3106.civilizations.sim.rail.build.VoxelResult;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.world.IntPair;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.LoadedLand;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

public final class RailConstructionService {
	private static final double DONE = 1e-9;
	private static final double LEAD_IN = 1.0;
	private static final double THROAT_REACH = 4.5;
	private static final double THROAT_SAMPLE_STEP = 0.5;

	private RailConstructionService() {
	}

	public static void register() {
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> {
			if (level == level.getServer().overworld()) {
				CivServer.find(level.getServer()).ifPresent(civ -> civ.railLoadedChunks()
					.add(new ChunkKey(chunk.getPos().x(), chunk.getPos().z())));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(RailConstructionService::tick);
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		RailTerrain terrain = new WorldRailTerrain(level);
		RailNetwork network = civ.state().rail;
		Set<ChunkKey> loadedNow = Set.copyOf(civ.railLoadedChunks());
		civ.railLoadedChunks().removeAll(loadedNow);
		Set<Integer> resumes = Set.copyOf(civ.railResumes());
		civ.railResumes().removeAll(resumes);
		boolean changed = false;
		for (RailEdge edge : network.edges.stream().sorted(Comparator.comparingInt(e -> e.id)).toList()) {
			if (edge.chunkIndex.isEmpty() && !edge.segments.isEmpty()) {
				ChunkIndex.reindex(edge);
				changed = true;
			}
			if (edge.waitsForAClearPlace()) {
				changed |= recheck(civ, level, terrain, edge, loadedNow, resumes.contains(edge.id));
			} else if (edge.status == EdgeStatus.BUILDING || edge.status == EdgeStatus.ACTIVE
					|| edge.status == EdgeStatus.ABANDONED) {
				changed |= stamp(server, civ, level, terrain, edge);
				repair(civ, level, terrain, edge, loadedNow);
			}
			if (edge.kind == EdgeKind.THROAT && edge.status == EdgeStatus.BUILDING && finished(edge)) {
				edge.status = EdgeStatus.ACTIVE;
				changed = true;
			}
		}
		changed |= retire(civ, level, terrain, network);
		if (changed) {
			civ.markDirty();
		}
	}

	public static int drain(ServerLevel level, CivServer civ, int budget) {
		RailBuilderDispatch.tick(level, civ,
			(bucket, item) -> BlockApplier.apply(level, owner(civ.state(), bucket.edgeId()), item, true),
			bucket -> complete(civ, bucket));
		int applied = civ.railWorkQueue().drain(
			chunk -> loaded(level, chunk),
			budget,
			(bucket, item) -> BlockApplier.apply(level, owner(civ.state(), bucket.edgeId()), item, false),
			bucket -> complete(civ, bucket));
		if (applied > 0) {
			civ.markDirty();
		}
		return applied;
	}

	public static double from(RailEdge edge, int entry) {
		ChunkSpan span = edge.chunkIndex.get(entry);
		return edge.stampedTo.getOrDefault(entry, span.sMin() - LEAD_IN);
	}

	public static double limit(RailEdge edge) {
		return edge.kind == EdgeKind.MAIN ? edge.builtDistance : edge.length();
	}

	private static boolean stamp(MinecraftServer server, CivServer civ, ServerLevel level, RailTerrain terrain,
			RailEdge edge) {
		for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
			ChunkSpan span = edge.chunkIndex.get(entry);
			double from = from(edge, entry);
			double to = Math.min(limit(edge), span.sMax());
			if (to - from <= DONE || !loaded(level, span.chunk()) || civ.railWorkQueue().has(edge.id, entry)) {
				continue;
			}
			VoxelResult result = RailVoxelizer.stamp(edge, span.chunk(), from, to, terrain, civ.railSettings(),
				keptArea(civ.state(), edge, span.chunk()));
			if (result.blockedAt().isPresent()) {
				block(server, civ, edge, result.blockedAt().get(), terrain);
				return true;
			}
			civ.railWorkQueue().add(new Bucket(edge.id, entry, to, span.chunk(), new ArrayDeque<>(result.items()), false));
		}
		return false;
	}

	private static void block(MinecraftServer server, CivServer civ, RailEdge edge, Pos at, RailTerrain terrain) {
		boolean trainsKeepTheOldTracks = edge.status == EdgeStatus.ACTIVE && edge.laying > 0;
		edge.status = trainsKeepTheOldTracks ? EdgeStatus.ACTIVE : EdgeStatus.BLOCKED;
		edge.blockedAt = at;
		civ.railWorkQueue().removeEdge(edge.id);
		int villageId = ownerId(edge);
		Villages.byId(civ.state(), villageId).ifPresent(v -> {
			v.log("Line " + edge.id + " is blocked at " + at.x() + " " + at.y() + " " + at.z() + " by "
				+ terrain.blockAt(at));
			Notifications.tellRulers(server, civ.state(), villageId, Component.literal(v.chronicle.getLast()));
		});
	}

	private static void repair(CivServer civ, ServerLevel level, RailTerrain terrain, RailEdge edge,
			Set<ChunkKey> loadedNow) {
		if (loadedNow.isEmpty() && edge.changedBeds.isEmpty()) {
			return;
		}
		for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
			ChunkSpan span = edge.chunkIndex.get(entry);
			Range range = new Range(span.sMin(), span.sMax()).grown(RailMaintenance.GAP_RADIUS);
			boolean changed = edge.changedBeds.stream().anyMatch(range::contains);
			if (!loadedNow.contains(span.chunk()) && !changed || !loaded(level, span.chunk())) {
				continue;
			}
			if (civ.railWorkQueue().has(edge.id, entry)) {
				if (changed || !edge.gaps.isEmpty()) {
					civ.railLoadedChunks().add(span.chunk());
				}
				continue;
			}
			if (from(edge, entry) < span.sMax() - DONE) {
				continue;
			}
			Predicate<Pos> kept = keptArea(civ.state(), edge, span.chunk());
			List<Double> gaps = edge.gaps.stream().filter(range::contains).toList();
			ArrayDeque<WorkItem> items = new ArrayDeque<>();
			if (!gaps.isEmpty()) {
				for (double gap : gaps) {
					RailVoxelizer.removeBed(edge, span.chunk(), gap - RailMaintenance.GAP_RADIUS,
						gap + RailMaintenance.GAP_RADIUS, terrain).stream()
						.filter(item -> !kept.test(item.pos())).forEach(items::add);
				}
			} else if (changed || RailMaintenance.safe(civ.state(), edge, (span.sMin() + span.sMax()) / 2)) {
				items.addAll(RailVoxelizer.repair(edge, span.chunk(), span.sMin() - LEAD_IN, span.sMax(), terrain,
					civ.railSettings(), kept));
			}
			if (!items.isEmpty()) {
				civ.railWorkQueue().add(new Bucket(edge.id, entry, span.sMax(), span.chunk(), items, true));
			}
		}
		edge.changedBeds.clear();
	}

	private static boolean recheck(CivServer civ, ServerLevel level, RailTerrain terrain, RailEdge edge,
			Set<ChunkKey> loadedNow, boolean resume) {
		Pos at = edge.blockedAt;
		if (at == null) {
			return unblock(civ, edge);
		}
		ChunkKey chunk = ChunkKey.ofBlock(at.x(), at.z());
		if (keptArea(civ.state(), edge, chunk).test(at)) {
			return unblock(civ, edge);
		}
		if (!(resume || loadedNow.contains(chunk)) || !loaded(level, chunk)) {
			return false;
		}
		String block = terrain.blockAt(at);
		boolean clear = block.equals(RailVoxelizer.AIR) || terrain.fluid(block) || terrain.removable(at, block);
		return clear && unblock(civ, edge);
	}

	static Predicate<Pos> keptArea(CivWorldState state, RailEdge edge, ChunkKey chunk) {
		return edge.kind == EdgeKind.THROAT ? stationArea(state, edge)
			: throatsAtEnds(state, edge).or(LineCrossings.toKeep(state.rail, edge, chunk)::keep);
	}

	private static Predicate<Pos> throatsAtEnds(CivWorldState state, RailEdge edge) {
		List<Vec3d> samples = state.rail.edges.stream()
			.filter(e -> e.kind == EdgeKind.THROAT && !e.segments.isEmpty())
			.filter(e -> e.fromNode == edge.fromNode || e.fromNode == edge.toNode)
			.flatMap(e -> e.curves().stream())
			.flatMap(curve -> samples(curve).stream())
			.toList();
		return pos -> samples.stream().anyMatch(s -> Math.hypot(pos.x() + 0.5 - s.x(), pos.z() + 0.5 - s.z())
			<= THROAT_REACH);
	}

	private static List<Vec3d> samples(RailSpline spline) {
		List<Vec3d> result = new ArrayList<>();
		for (double s = 0; s < spline.length(); s += THROAT_SAMPLE_STEP) {
			result.add(spline.sampleAt(s));
		}
		result.add(spline.sampleAt(spline.length()));
		return result;
	}

	private static Predicate<Pos> stationArea(CivWorldState state, RailEdge edge) {
		Set<Long> columns = Villages.byId(state, edge.stationVillageId).stream()
			.flatMap(v -> v.buildings.stream())
			.filter(b -> b.id() == edge.stationBuildingId)
			.flatMap(b -> b.footprint().stream())
			.map(p -> IntPair.key(p.x(), p.z()))
			.collect(Collectors.toSet());
		return pos -> columns.contains(IntPair.key(pos.x(), pos.z()));
	}

	private static boolean unblock(CivServer civ, RailEdge edge) {
		edge.blockedAt = null;
		edge.status = edge.status == EdgeStatus.BLOCKED ? EdgeStatus.BUILDING : edge.status;
		if (edge.kind == EdgeKind.MAIN) {
			Villages.byId(civ.state(), edge.ownerVillageId)
				.ifPresent(v -> RailProgress.assign(v, edge, civ.railSettings()));
		}
		return true;
	}

	private static boolean retire(CivServer civ, ServerLevel level, RailTerrain terrain, RailNetwork network) {
		boolean changed = false;
		for (RailEdge edge : List.copyOf(network.retiredThroats)) {
			if (finished(edge) && !civ.railWorkQueue().hasEdge(edge.id)) {
				network.retiredThroats.remove(edge);
				changed = true;
				continue;
			}
			for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
				ChunkSpan span = edge.chunkIndex.get(entry);
				if (edge.stampedTo.getOrDefault(entry, span.sMin()) >= span.sMax() - DONE
						|| !loaded(level, span.chunk()) || civ.railWorkQueue().has(edge.id, entry)) {
					continue;
				}
				List<WorkItem> items = RailVoxelizer.removeBed(edge, span.chunk(), span.sMin() - LEAD_IN, span.sMax(), terrain);
				civ.railWorkQueue().add(new Bucket(edge.id, entry, span.sMax(), span.chunk(), new ArrayDeque<>(items), false));
			}
		}
		return changed;
	}

	private static boolean finished(RailEdge edge) {
		for (int entry = 0; entry < edge.chunkIndex.size(); entry++) {
			if (edge.stampedTo.getOrDefault(entry, Double.NEGATIVE_INFINITY) < edge.chunkIndex.get(entry).sMax() - DONE) {
				return false;
			}
		}
		return true;
	}

	private static void complete(CivServer civ, Bucket bucket) {
		if (bucket.repair()) {
			return;
		}
		find(civ.state().rail, bucket.edgeId())
			.ifPresent(edge -> edge.stampedTo.merge(bucket.entry(), bucket.targetS(), Math::max));
		civ.markDirty();
	}

	public static Optional<RailEdge> find(RailNetwork network, int edgeId) {
		return Stream.concat(network.edges.stream(), network.retiredThroats.stream())
			.filter(e -> e.id == edgeId)
			.findFirst();
	}

	private static int ownerId(RailEdge edge) {
		return edge.kind == EdgeKind.MAIN ? edge.ownerVillageId : edge.stationVillageId;
	}

	private static Optional<Village> owner(CivWorldState state, int edgeId) {
		return find(state.rail, edgeId).flatMap(edge -> Villages.byId(state, ownerId(edge)));
	}

	private static boolean loaded(ServerLevel level, ChunkKey chunk) {
		return LoadedLand.isChunkLoaded(level, chunk.x(), chunk.z());
	}
}
