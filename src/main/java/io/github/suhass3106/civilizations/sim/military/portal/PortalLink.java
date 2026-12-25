package io.github.suhass3106.civilizations.sim.military.portal;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

public final class PortalLink {
	public final int id;
	public final int kingdomId;
	public final int firstVillageId;
	public final int secondVillageId;
	public final Pos firstPortal;
	public final Pos secondPortal;
	public final RoadSize size;
	public double finishedParts;
	public final Set<Integer> laid = new TreeSet<>();
	public final Set<Integer> broken = new TreeSet<>();

	public PortalLink(int id, int kingdomId, int firstVillageId, int secondVillageId, Pos firstPortal, Pos secondPortal,
			RoadSize size) {
		this.id = id;
		this.kingdomId = kingdomId;
		this.firstVillageId = firstVillageId;
		this.secondVillageId = secondVillageId;
		this.firstPortal = firstPortal;
		this.secondPortal = secondPortal;
		this.size = size;
	}

	public NetherRoad road() {
		return NetherRoad.between(id, firstPortal, secondPortal, size);
	}

	public boolean isFinished() {
		return finishedParts >= road().parts().size();
	}

	public boolean isOpen() {
		return isFinished() && broken.isEmpty();
	}

	public PortalLink copy() {
		PortalLink link = new PortalLink(id, kingdomId, firstVillageId, secondVillageId, firstPortal, secondPortal,
			size);
		link.finishedParts = finishedParts;
		link.laid.addAll(laid);
		link.broken.addAll(broken);
		return link;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof PortalLink link
			&& id == link.id
			&& kingdomId == link.kingdomId
			&& firstVillageId == link.firstVillageId
			&& secondVillageId == link.secondVillageId
			&& firstPortal.equals(link.firstPortal)
			&& secondPortal.equals(link.secondPortal)
			&& size.equals(link.size)
			&& finishedParts == link.finishedParts
			&& laid.equals(link.laid)
			&& broken.equals(link.broken);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, kingdomId, firstVillageId, secondVillageId, firstPortal, secondPortal, size, finishedParts,
			laid, broken);
	}
}
