package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.news.Message;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.news.Report;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Map;

final class NewsCodecs {
	static final Codec<Report> REPORT = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(Report::villageId),
		Codec.LONG.fieldOf("tick").forGetter(Report::tick),
		Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("goods", Map.of()).forGetter(Report::goods),
		Codec.LONG.optionalFieldOf("food", 0L).forGetter(Report::food),
		Codec.INT.optionalFieldOf("citizens", 0).forGetter(Report::citizens),
		Codec.INT.optionalFieldOf("soldiers", 0).forGetter(Report::soldiers)
	).apply(i, Report::new));

	static final Codec<Radar.Track> RADAR_TRACK = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("kingdom").forGetter(Radar.Track::kingdomId),
		Codec.INT.fieldOf("craft").forGetter(Radar.Track::craftId),
		RailCodecs.VEC3D.fieldOf("place").forGetter(Radar.Track::place),
		Limits.oneOf(UnitType.Domain.class).fieldOf("domain").forGetter(Radar.Track::domain),
		Codec.LONG.fieldOf("seen").forGetter(Radar.Track::seenTick)
	).apply(i, Radar.Track::new));

	static Codec<Message> message(Codec<Vec3d> place, Codec<SoldierId> soldier) {
		return RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("id").forGetter(Message::id),
			Codec.INT.fieldOf("kingdom").forGetter(Message::kingdomId),
			Codec.INT.optionalFieldOf("battle", 0).forGetter(Message::battleId),
			Codec.STRING.fieldOf("event").forGetter(Message::event),
			Codec.STRING.listOf().fieldOf("words").forGetter(Message::words),
			REPORT.optionalFieldOf("report").forGetter(Message::report),
			soldier.optionalFieldOf("carrier").forGetter(Message::carrier),
			ArmyLifeCodecs.march(place).fieldOf("march").forGetter(Message::march),
			Codec.LONG.fieldOf("sent").forGetter(Message::sentTick),
			Codec.LONG.fieldOf("travel").forGetter(Message::travelTicks),
			Codec.BOOL.optionalFieldOf("lost", false).forGetter(Message::lost),
			Codec.BOOL.optionalFieldOf("second_try", false).forGetter(Message::secondTry)
		).apply(i, Message::new));
	}

	private NewsCodecs() {
	}
}
