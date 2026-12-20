package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

public final class PatrolGoal extends Goal {
	private static final double SPEED = 0.55;
	private static final double REACH_SQUARED = 6.25;
	private static final int PAUSE_TICKS = 40;

	private final CitizenEntity body;
	private List<BlockPos> points = List.of();
	private int index;
	private int pause;

	public PatrolGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE));
	}

	@Override
	public boolean canUse() {
		return body.job() == Job.GUARD && body.activity() == Activity.WORK && body.getTarget() == null
			&& body.village().isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		points = body.village().map(this::waypoints).orElse(List.of());
		if (!points.isEmpty()) {
			index = Math.floorMod(body.citizenId(), points.size());
			pause = 0;
			moveToCurrent();
		}
	}

	@Override
	public void tick() {
		if (points.isEmpty()) {
			return;
		}
		BlockPos target = points.get(index);
		if (body.distanceToSqr(target.getX() + 0.5, target.getY(), target.getZ() + 0.5) <= REACH_SQUARED) {
			if (pause <= 0) {
				pause = PAUSE_TICKS;
			} else if (--pause == 0) {
				index = (index + 1) % points.size();
				moveToCurrent();
			}
		} else if (body.getNavigation().isDone()) {
			moveToCurrent();
		}
	}

	@Override
	public void stop() {
		body.getNavigation().stop();
	}

	private void moveToCurrent() {
		BlockPos target = points.get(index);
		body.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, SPEED);
	}

	private List<BlockPos> waypoints(Village village) {
		List<BlockPos> result = new ArrayList<>();
		int y = village.centre.y();
		result.add(new BlockPos(village.centre.x(), y, village.centre.z()));
		if (body.level() instanceof ServerLevel level && village.siteKey != null) {
			Optional<WorldPlan> plan = WorldPlan.of(level);
			if (plan.isPresent()) {
				SettlementPlan layout = plan.get().settlement(SiteKey.parse(village.siteKey));
				for (SettlementPlan.Exit exit : layout.exits()) {
					result.add(new BlockPos(exit.x(), y, exit.z()));
				}
				for (SettlementPlan.Street street : layout.streets()) {
					result.add(new BlockPos(street.minX(), y, street.minZ()));
					result.add(new BlockPos(street.maxX(), y, street.maxZ()));
				}
				return List.copyOf(result);
			}
		}
		for (Building b : village.buildings) {
			Pos p = b.origin();
			result.add(new BlockPos(p.x(), p.y(), p.z()));
		}
		int edge = Math.max(8, Math.min(24, village.buildRadius - 4));
		result.add(new BlockPos(village.centre.x() + edge, y, village.centre.z()));
		result.add(new BlockPos(village.centre.x() - edge, y, village.centre.z()));
		result.add(new BlockPos(village.centre.x(), y, village.centre.z() + edge));
		result.add(new BlockPos(village.centre.x(), y, village.centre.z() - edge));
		return List.copyOf(result);
	}
}
