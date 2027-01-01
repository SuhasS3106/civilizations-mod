package io.github.suhass3106.civilizations.network;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RailSyncPayload(boolean full, List<EdgeView> edges, List<Integer> removed) implements CustomPacketPayload {
	public static final Type<RailSyncPayload> TYPE =
		new Type<>(Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "rail_sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, RailSyncPayload> CODEC =
		StreamCodec.of((buf, payload) -> write(buf, payload), RailSyncPayload::read);

	@Override
	public Type<RailSyncPayload> type() {
		return TYPE;
	}

	public static void write(FriendlyByteBuf buf, RailSyncPayload payload) {
		buf.writeBoolean(payload.full);
		buf.writeVarInt(payload.edges.size());
		for (EdgeView edge : payload.edges) {
			buf.writeVarInt(edge.id());
			buf.writeEnum(edge.kind());
			buf.writeEnum(edge.status());
			buf.writeDouble(edge.builtDistance());
			buf.writeVarInt(edge.tracks());
			buf.writeVarInt(edge.laying());
			buf.writeVarInt(edge.side());
			buf.writeCollection(edge.places(), FriendlyByteBuf::writeVarInt);
			writeJoints(buf, edge.joints());
			buf.writeCollection(edge.gaps(), FriendlyByteBuf::writeDouble);
			buf.writeBoolean(edge.divided());
			buf.writeVarInt(edge.segments().size());
			for (CubicBezier3D segment : edge.segments()) {
				for (Vec3d p : List.of(segment.p0(), segment.p1(), segment.p2(), segment.p3())) {
					buf.writeDouble(p.x());
					buf.writeDouble(p.y());
					buf.writeDouble(p.z());
				}
			}
		}
		buf.writeVarInt(payload.removed.size());
		payload.removed.forEach(buf::writeVarInt);
	}

	public static RailSyncPayload read(FriendlyByteBuf buf) {
		boolean full = buf.readBoolean();
		int count = buf.readVarInt();
		List<EdgeView> edges = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			int id = buf.readVarInt();
			EdgeKind kind = buf.readEnum(EdgeKind.class);
			EdgeStatus status = buf.readEnum(EdgeStatus.class);
			double built = buf.readDouble();
			int tracks = buf.readVarInt();
			int laying = buf.readVarInt();
			int side = buf.readVarInt();
			List<Integer> places = List.copyOf(buf.readList(FriendlyByteBuf::readVarInt));
			Joints joints = readJoints(buf);
			List<Double> gaps = List.copyOf(buf.readList(FriendlyByteBuf::readDouble));
			boolean divided = buf.readBoolean();
			int segmentCount = buf.readVarInt();
			List<CubicBezier3D> segments = new ArrayList<>(segmentCount);
			for (int k = 0; k < segmentCount; k++) {
				segments.add(new CubicBezier3D(point(buf), point(buf), point(buf), point(buf)));
			}
			edges.add(new EdgeView(id, kind, status, List.copyOf(segments), built, tracks, laying, side,
				places, joints, gaps, divided));
		}
		int removedCount = buf.readVarInt();
		List<Integer> removed = new ArrayList<>(removedCount);
		for (int i = 0; i < removedCount; i++) {
			removed.add(buf.readVarInt());
		}
		return new RailSyncPayload(full, List.copyOf(edges), List.copyOf(removed));
	}

	static void writeJoints(FriendlyByteBuf buf, Joints joints) {
		RealmPartCodec.writeList(buf, joints.ranges(), (to, range) -> {
			to.writeDouble(range.start());
			to.writeDouble(range.end());
		});
	}

	static Joints readJoints(FriendlyByteBuf buf) {
		return new Joints(RealmPartCodec.readList(buf, from -> new Range(from.readDouble(), from.readDouble())));
	}

	private static Vec3d point(FriendlyByteBuf buf) {
		return new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
	}
}
