package io.github.suhass3106.civilizations.citizen.goal;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CitizenSchedule.Activity;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;

public final class FarmFieldGoal extends Goal {
	private static final double SPEED = 0.5;
	private static final int SWING_INTERVAL = 40;
	private static final int COLUMN_TICKS = 200;
	private static final int TICKS_BETWEEN_SEARCHES = 20;
	private final CitizenEntity body;
	private Pos column;
	private int ticks;
	private int nextSearch;

	public FarmFieldGoal(CitizenEntity body) {
		this.body = body;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return body.job() == Job.FARMER && body.activity() == Activity.WORK && field().isPresent();
	}

	@Override
	public boolean canContinueToUse() {
		return canUse();
	}

	@Override
	public void start() {
		ticks = 0;
		pickColumn();
	}

	@Override
	public void tick() {
		ticks++;
		if (ticks % COLUMN_TICKS == 0) {
			pickColumn();
		}
		if (column == null) {
			return;
		}
		double distance = body.distanceToSqr(column.x() + 0.5, column.y(), column.z() + 0.5);
		if (distance > 2.0) {
			if (body.getNavigation().isDone() && ticks >= nextSearch) {
				nextSearch = ticks + TICKS_BETWEEN_SEARCHES;
				body.getNavigation().moveTo(column.x() + 0.5, column.y(), column.z() + 0.5, SPEED);
			}
			return;
		}
		body.getLookControl().setLookAt(column.x() + 0.5, column.y() - 0.5, column.z() + 0.5);
		if (ticks % SWING_INTERVAL == 0) {
			body.swing(InteractionHand.MAIN_HAND);
		}
	}

	private void pickColumn() {
		nextSearch = ticks;
		Optional<Building> field = field();
		if (field.isEmpty() || field.get().footprint().isEmpty()) {
			column = null;
			return;
		}
		List<Pos> columns = field.get().footprint().stream()
			.sorted(Comparator.comparingInt(Pos::x).thenComparingInt(Pos::z)).toList();
		column = columns.get(body.getRandom().nextInt(columns.size()));
		body.getNavigation().stop();
	}

	private Optional<Building> field() {
		Optional<Village> village = body.village();
		if (village.isEmpty()) {
			return Optional.empty();
		}
		List<Building> fields = village.get().buildings.stream()
			.filter(Building::isField)
			.sorted(Comparator.comparingInt(Building::id)).toList();
		if (fields.isEmpty()) {
			return Optional.empty();
		}
		List<Citizen> farmers = village.get().citizens.stream()
			.filter(c -> c.livingAdult() && c.job == Job.FARMER && !c.striking)
			.sorted(Comparator.comparingInt(c -> c.id)).toList();
		int index = Math.max(0, farmers.indexOf(body.record().orElse(null)));
		return Optional.of(fields.get(index % fields.size()));
	}
}
