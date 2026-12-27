package io.github.suhass3106.civilizations.sim;

import java.util.Objects;

public final class Citizen {
	public final int id;
	public final String name;
	public Job job = Job.IDLE;
	public Job jobOverride;
	public Integer homeBuildingId;
	public boolean child;
	public final boolean nitwit;
	public boolean dead;
	public boolean striking;
	public String variant = "minecraft:plains";
	public String profession;
	public String tradeData;
	public int childDaysLeft;
	public Integer railEdgeId;
	public Integer workplaceId;
	public Integer workplaceOverride;

	public Citizen(int id, String name, boolean child, boolean nitwit) {
		this.id = id;
		this.name = name;
		this.child = child;
		this.nitwit = nitwit;
	}

	public boolean livingAdult() {
		return !dead && !child;
	}

	public boolean soldier() {
		return livingAdult() && job == Job.SOLDIER;
	}

	public boolean civilianAdult() {
		return livingAdult() && job != Job.SOLDIER;
	}

	public boolean townBuilder() {
		return builderAtWork() && railEdgeId == null;
	}

	public boolean railBuilder() {
		return builderAtWork() && railEdgeId != null;
	}

	private boolean builderAtWork() {
		return livingAdult() && job == Job.BUILDER && !striking;
	}

	public boolean employed() {
		return !dead && job != Job.IDLE && !striking;
	}

	public Citizen copy() {
		return copyWithId(id);
	}

	public Citizen copyWithId(int newId) {
		Citizen c = new Citizen(newId, name, child, nitwit);
		c.job = job;
		c.jobOverride = jobOverride;
		c.homeBuildingId = homeBuildingId;
		c.dead = dead;
		c.striking = striking;
		c.variant = variant;
		c.profession = profession;
		c.tradeData = tradeData;
		c.childDaysLeft = childDaysLeft;
		c.railEdgeId = railEdgeId;
		c.workplaceId = workplaceId;
		c.workplaceOverride = workplaceOverride;
		return c;
	}

	public Citizen movedTo(Village target) {
		Citizen moved = copyWithId(target.newId());
		moved.homeBuildingId = null;
		moved.workplaceId = null;
		moved.workplaceOverride = null;
		moved.railEdgeId = null;
		moved.jobOverride = null;
		return moved;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Citizen c
			&& id == c.id
			&& name.equals(c.name)
			&& job == c.job
			&& jobOverride == c.jobOverride
			&& Objects.equals(homeBuildingId, c.homeBuildingId)
			&& child == c.child
			&& nitwit == c.nitwit
			&& dead == c.dead
			&& striking == c.striking
			&& variant.equals(c.variant)
			&& Objects.equals(profession, c.profession)
			&& Objects.equals(tradeData, c.tradeData)
			&& childDaysLeft == c.childDaysLeft
			&& Objects.equals(railEdgeId, c.railEdgeId)
			&& Objects.equals(workplaceId, c.workplaceId)
			&& Objects.equals(workplaceOverride, c.workplaceOverride);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, name, job, jobOverride, homeBuildingId, child, nitwit, dead, striking, variant, profession, tradeData,
			childDaysLeft, railEdgeId, workplaceId, workplaceOverride);
	}
}
