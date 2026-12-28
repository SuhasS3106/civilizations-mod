package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.air.Drop;
import io.github.suhass3106.civilizations.sim.military.air.Fall;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCapture;
import io.github.suhass3106.civilizations.sim.military.craft.CraftCare;
import java.util.List;

final class CraftCodecs {
	static final Codec<CraftCare> CARE = RecordCodecBuilder.create(i -> i.group(
		Limits.between("condition", 0, 1).optionalFieldOf("condition", 1.0).forGetter(CraftCare::condition),
		Codec.BOOL.optionalFieldOf("in_reserve", false).forGetter(CraftCare::inReserve),
		Limits.wholeAtLeastZero("reserve_days").optionalFieldOf("reserve_days", 0).forGetter(CraftCare::reserveDays),
		Codec.LONG.optionalFieldOf("ticks_to_ready", 0L).forGetter(CraftCare::ticksToReady)
	).apply(i, CraftCare::new));

	static final Codec<CraftCapture> CAPTURE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(CraftCapture::kingdomId),
		Codec.LONG.fieldOf("ticks").forGetter(CraftCapture::ticks)
	).apply(i, CraftCapture::new));

	private static final Codec<Drop> DROP = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("army").forGetter(Drop::armyId),
		Codec.INT.listOf().optionalFieldOf("squads", List.of()).forGetter(Drop::squads),
		RailCodecs.VEC3D.listOf().optionalFieldOf("places", List.of()).forGetter(Drop::places)
	).apply(i, Drop::new));

	static final Codec<Fall> FALL = RecordCodecBuilder.create(i -> i.group(
		RailCodecs.VEC3D.listOf().optionalFieldOf("places", List.of()).forGetter(Fall::places),
		RailCodecs.VEC3D.fieldOf("meeting").forGetter(Fall::meeting),
		Codec.LONG.fieldOf("since").forGetter(Fall::sinceTick),
		Codec.BOOL.optionalFieldOf("landed", false).forGetter(Fall::landed)
	).apply(i, Fall::new));

	static final Codec<Mission> MISSION = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(Mission.Kind.class).fieldOf("kind").forGetter(Mission::kind),
		Codec.INT.fieldOf("airfield").forGetter(Mission::airfieldId),
		Codec.INT.fieldOf("town").forGetter(Mission::townId),
		RailCodecs.VEC3D.fieldOf("target").forGetter(Mission::target),
		Limits.oneOf(Manoeuvre.class).fieldOf("manoeuvre").forGetter(Mission::manoeuvre),
		Codec.LONG.optionalFieldOf("since", 0L).forGetter(Mission::since),
		Codec.LONG.optionalFieldOf("cargo", 0L).forGetter(Mission::cargo),
		DROP.optionalFieldOf("drop", Drop.NONE).forGetter(Mission::drop),
		Codec.INT.optionalFieldOf("ship").forGetter(Mission::shipId)
	).apply(i, Mission::new));

	private CraftCodecs() {
	}
}
