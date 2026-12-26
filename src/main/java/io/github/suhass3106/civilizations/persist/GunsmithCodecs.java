package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithOffer.Kind;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithShop;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithShop.Masterwork;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithWork;
import java.util.List;
import java.util.Map;

public final class GunsmithCodecs {
	public static final int DEAREST = 128;

	private record Numbered(SoldierId id, GunsmithWork work) {
	}

	private static final Codec<GunsmithOffer> OFFER = RecordCodecBuilder.create(i -> i.group(
		Limits.oneOf(Kind.class).fieldOf("kind").forGetter(GunsmithOffer::kind),
		Codec.STRING.fieldOf("item").forGetter(GunsmithOffer::item),
		Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(GunsmithOffer::count),
		Codec.intRange(1, DEAREST).fieldOf("price").forGetter(GunsmithOffer::price),
		Codec.intRange(1, 5).fieldOf("level").forGetter(GunsmithOffer::level),
		Codec.intRange(1, 64).optionalFieldOf("uses", 4).forGetter(GunsmithOffer::uses),
		Codec.unboundedMap(Codec.STRING, Codec.STRING).optionalFieldOf("attachments", Map.of())
			.forGetter(GunsmithOffer::attachments),
		Codec.STRING.optionalFieldOf("topic", "").forGetter(GunsmithOffer::topic)
	).apply(i, GunsmithOffer::new));

	private static final Codec<Masterwork> MASTERWORK = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("gun").forGetter(Masterwork::weaponId),
		Codec.intRange(1, 1000).fieldOf("days").forGetter(Masterwork::days),
		Codec.intRange(1, DEAREST).fieldOf("price").forGetter(Masterwork::price),
		Codec.STRING.listOf(1, 256).fieldOf("names").forGetter(Masterwork::names)
	).apply(i, Masterwork::new));

	public static final Codec<GunsmithShop> SHOP = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(GunsmithShop::id),
		Codec.STRING.fieldOf("topic").forGetter(GunsmithShop::topic),
		Codec.intRange(0, 1_000_000).listOf(1, 5).fieldOf("levels").forGetter(GunsmithShop::levels),
		Codec.intRange(0, 64).fieldOf("guns_per_day").forGetter(GunsmithShop::gunsPerDay),
		Codec.intRange(0, 10_000).fieldOf("most_guns").forGetter(GunsmithShop::mostGuns),
		Codec.LONG.fieldOf("metal").forGetter(GunsmithShop::metal),
		Codec.LONG.fieldOf("wood").forGetter(GunsmithShop::wood),
		Codec.intRange(0, 100).fieldOf("order_days").forGetter(GunsmithShop::orderDays),
		Codec.intRange(1, 1000).fieldOf("repair_price").forGetter(GunsmithShop::repairPrice),
		MASTERWORK.fieldOf("masterwork").forGetter(GunsmithShop::masterwork),
		OFFER.listOf().fieldOf("offers").forGetter(GunsmithShop::offers)
	).apply(i, GunsmithShop::new));

	private static final Codec<Numbered> NUMBERED = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("village").forGetter(n -> n.id().villageId()),
		Codec.INT.fieldOf("citizen").forGetter(n -> n.id().citizenId()),
		Codec.INT.optionalFieldOf("guns_made", 0).forGetter(n -> n.work().gunsMade()),
		Codec.LONG.optionalFieldOf("last_masterwork_day", GunsmithWork.NEVER).forGetter(n -> n.work().lastMasterworkDay()),
		AttachmentCodecs.BUILD.optionalFieldOf("masterwork").forGetter(n -> n.work().masterwork())
	).apply(i, (village, citizen, guns, day, masterwork) ->
		new Numbered(new SoldierId(village, citizen), new GunsmithWork(guns, day, masterwork))));

	static final Codec<List<Map.Entry<SoldierId, GunsmithWork>>> WORK = NUMBERED.listOf().xmap(
		list -> list.stream().map(n -> Map.entry(n.id(), n.work())).toList(),
		entries -> entries.stream().map(e -> new Numbered(e.getKey(), e.getValue())).toList());

	private GunsmithCodecs() {
	}
}
