package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.sim.construction.NearWork;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;

public final class BuildTaskGoal extends Goal {
	private static final double SPEED = 0.6;
	private final CitizenEntity body;
	private int swings;
	private int sinceSwing;
	private WorkItem current;

	public BuildTaskGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return body.task().isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		reset();
	}

	private void reset() {
		current = body.task().orElse(null);
		swings = 0;
		sinceSwing = 0;
	}

	@Override
	public void tick() {
		WorkItem item = body.task().orElse(null);
		if (item == null) {
			return;
		}
		if (item != current) {
			reset();
		}
		CivServer civ = CivServer.get(((ServerLevel) body.level()).getServer());
		double x = item.pos().x() + 0.5;
		double y = item.pos().y();
		double z = item.pos().z() + 0.5;
		double reach = civ.builderReach();
		if (body.distanceToSqr(x, y, z) > reach * reach) {
			if (body.getNavigation().isDone()) {
				body.getNavigation().moveTo(x, y, z, SPEED);
			}
			return;
		}
		body.getNavigation().stop();
		body.getLookControl().setLookAt(x, y + 0.5, z);
		sinceSwing++;
		if (swings == 0 || sinceSwing >= civ.swingTicks()) {
			body.swing(InteractionHand.MAIN_HAND);
			swings++;
			sinceSwing = 0;
		}
		if (swings >= 2) {
			NearWork work = civ.nearWork().get(body.villageId());
			if (work != null) {
				work.reached(body.citizenId());
			}
		}
	}
}
