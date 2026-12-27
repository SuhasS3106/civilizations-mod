package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.construction.DockPaths.Answer;
import io.github.suhass3106.civilizations.construction.LandRights.Land;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.PlacedTemplate;
import io.github.suhass3106.civilizations.sim.placement.EntranceSide;
import io.github.suhass3106.civilizations.sim.placement.PathGround;
import io.github.suhass3106.civilizations.sim.placement.PathPlan;
import io.github.suhass3106.civilizations.sim.placement.PathPlanner;
import io.github.suhass3106.civilizations.sim.placement.PlacementValidator.Invalid;
import io.github.suhass3106.civilizations.sim.placement.RoadNetwork;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerLevel;

public final class DockPathSearch {
	private final ServerLevel level;
	private final CivServer civ;
	private final WorldPathGround ground;
	private final Pos entrance;
	private final Set<Pos> roads;
	private final boolean surveying;
	private final boolean withoutRoads;
	private Optional<PathPlanner> planner = Optional.empty();
	private Optional<Answer> answer = Optional.empty();

	public DockPathSearch(ServerLevel level, CivServer civ, Village village, PlacedTemplate site, Set<Pos> network,
			WorldPathGround ground) {
		this.level = level;
		this.civ = civ;
		this.ground = ground;
		entrance = site.entrance();
		roads = DockPaths.withPlannedPaths(village, network);
		surveying = ground.land().anyOf(site.footprint(), Land.UNKNOWN);
		withoutRoads = network.isEmpty();
		if (ground.land().anyOf(site.footprint(), Land.FOREIGN)) {
			answer = Optional.of(Answer.refused(Invalid.FOREIGN_LAND, false, false));
		} else if (RoadNetwork.touches(entrance, roads)) {
			answer = Optional.of(surveying ? Answer.refused(Invalid.NO_PATH, true, false)
				: new Answer(PathPlan.NONE, Optional.empty(), false, false));
		} else if (failedOnThisCoast()) {
			answer = Optional.of(Answer.refused(Invalid.NO_PATH, !ground.withoutAPath().equals(Optional.of(entrance)),
				ground.missesChunks()));
		} else {
			start(site);
		}
	}

	private boolean failedOnThisCoast() {
		return ground.withoutAPath().filter(failed -> failed.horizontalDistance(entrance) <= DockPaths.SAME_COAST)
			.isPresent();
	}

	private void start(PlacedTemplate site) {
		Set<Pos> columns = site.footprint().stream().map(p -> new Pos(p.x(), 0, p.z())).collect(Collectors.toSet());
		PathGround besideTheSite = (x, z) -> columns.contains(new Pos(x, 0, z)) ? PathGround.Column.BLOCKED
			: ground.at(x, z);
		planner = EntranceSide.outward(columns, entrance)
			.map(outward -> PathPlanner.start(entrance, outward, roads, besideTheSite));
		answerWhenFinished();
	}

	public long search(long limit) {
		if (answer.isPresent()) {
			return 0;
		}
		long work = planner.orElseThrow().search(limit);
		answerWhenFinished();
		return work;
	}

	public Optional<Answer> answer() {
		return answer;
	}

	private void answerWhenFinished() {
		if (planner.filter(search -> !search.isFinished()).isEmpty()) {
			answer = Optional.of(answerTo(planner.flatMap(PathPlanner::result)));
		}
	}

	private Answer answerTo(Optional<PathPlan> path) {
		boolean missing = ground.missesChunks() || withoutRoads;
		if (path.isEmpty()) {
			ground.noPathFrom(entrance);
			return Answer.refused(Invalid.NO_PATH, surveying, missing);
		}
		if (surveying || ground.land().anyOf(path.get().blocks(), Land.UNKNOWN)) {
			return Answer.refused(Invalid.NO_PATH, true, missing);
		}
		return new Answer(path.get().withSurface(DockPaths.surface(level, civ, path.get(), roads)), Optional.empty(), false,
			missing);
	}
}
