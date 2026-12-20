package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Link {
	public record Shipment(String good, long amount, long arrivesAtTick) {
	}

	public final int fromVillageId;
	public final int toVillageId;
	public final LinkKind kind;
	public LinkState state;
	public final int length;
	public final List<Pos> path = new ArrayList<>();
	public final List<Shipment> shipments = new ArrayList<>();

	public Link(int fromVillageId, int toVillageId, LinkKind kind, LinkState state, int length) {
		this.fromVillageId = fromVillageId;
		this.toVillageId = toVillageId;
		this.kind = kind;
		this.state = state;
		this.length = length;
	}

	public Link copy() {
		Link l = new Link(fromVillageId, toVillageId, kind, state, length);
		l.path.addAll(path);
		l.shipments.addAll(shipments);
		return l;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Link l
			&& fromVillageId == l.fromVillageId
			&& toVillageId == l.toVillageId
			&& kind == l.kind
			&& state == l.state
			&& length == l.length
			&& path.equals(l.path)
			&& shipments.equals(l.shipments);
	}

	@Override
	public int hashCode() {
		return Objects.hash(fromVillageId, toVillageId, kind, state, length, path, shipments);
	}
}
