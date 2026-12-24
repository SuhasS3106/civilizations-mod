package io.github.suhass3106.civilizations.sim.military.gun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.AttachmentCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.persist.WeaponCodecsTest;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

public class GunBuildTest {
	private static final Path FILES = Path.of("src/main/resources/data/civilizations/civ_attachment");
	private static final Map<String, Attachment> KNOWN =
		Stream.of("bayonet", "long_barrel", "ring_sight", "heavy_stock", "copper").map(GunBuildTest::load)
			.collect(Collectors.toMap(Attachment::id, Function.identity()));
	private static final GunStats MUSKET = WeaponCodecsTest.musket();
	private static final GunBuild PLAIN = GunBuild.plain("civilizations:musket");

	private static Attachment load(String name) {
		return AttachmentCodecs.ATTACHMENT.parse(JsonOps.INSTANCE, TestCatalogs.json(FILES.resolve(name + ".json")))
			.getOrThrow();
	}

	private static Attachment part(String name) {
		return KNOWN.get("civilizations:" + name);
	}

	private static GunStats stats(GunBuild build) {
		return build.stats(MUSKET, id -> Optional.ofNullable(KNOWN.get(id)));
	}

	@Test
	void eachAttachmentHasOneBetterAndOneWorseValue() {
		for (Attachment attachment : KNOWN.values()) {
			assertEquals(2, attachment.factors().size(), attachment.id());
			List<Boolean> better = attachment.factors().entrySet().stream()
				.map(factor -> factor.getKey().isBetter(1, factor.getValue())).toList();
			assertTrue(better.contains(true) && better.contains(false), attachment.id());
		}
	}

	@Test
	void twoAttachmentsInOneSlotAreRefused() {
		GunBuild withBayonet = PLAIN.attach(MUSKET, "barrel", part("bayonet")).orElseThrow();
		assertTrue(withBayonet.attach(MUSKET, "barrel", part("long_barrel")).isEmpty());
		assertTrue(PLAIN.attach(MUSKET, "sight", part("bayonet")).isEmpty(), "the wrong slot");
		assertTrue(PLAIN.attach(MUSKET, "metal", part("copper")).isEmpty(), "a metal is not an attachment");
	}

	@Test
	void woodChangesNoNumber() {
		assertEquals(MUSKET, stats(GunBuild.of(MUSKET.id(), "", "minecraft:oak_planks")));
	}

	@Test
	void copperChangesReloadAndDamage() {
		GunStats copper = stats(GunBuild.of(MUSKET.id(), "civilizations:copper", ""));
		assertEquals(51, copper.reloadTicks());
		assertEquals(12.6, copper.damage(), 1e-9);
		assertEquals(MUSKET.goodRange(), copper.goodRange());
	}

	@Test
	void missingBuildIsAPlainMusket() {
		assertEquals(MUSKET, stats(PLAIN));
	}

	@Test
	void attachmentsChangeTheirNumbers() {
		GunStats all = stats(PLAIN.attach(MUSKET, "barrel", part("bayonet"))
			.flatMap(build -> build.attach(MUSKET, "sight", part("ring_sight")))
			.flatMap(build -> build.attach(MUSKET, "stock", part("heavy_stock"))).orElseThrow());
		assertEquals(6, all.handling().closeDamage(), 1e-9);
		assertEquals(5, all.handling().aimTicks());
		assertEquals(0.42, all.spreadAimed(), 1e-9);
		assertEquals(0.63, all.handling().aimedView(), 1e-9);
		assertEquals(1.75, all.recoil(), 1e-9);
		assertEquals(0.34, all.handling().aimedWalk(), 1e-9);
	}

	@Test
	void masterworkHasOneMoreSlotForAnyAttachment() {
		GunBuild master = PLAIN.masterwork("Old Thunder", "Ada").attach(MUSKET, "barrel", part("bayonet")).orElseThrow();
		assertTrue(master.attach(MUSKET, "extra_1", part("long_barrel")).isPresent());
		assertTrue(master.attach(MUSKET, "extra_1", part("bayonet")).isEmpty(), "the same attachment again");
	}

	@Test
	void buildSurvivesASave() {
		GunBuild build = PLAIN.masterwork("Old Thunder", "Ada").attach(MUSKET, "barrel", part("bayonet")).orElseThrow()
			.styled(0x336699, "Thunder");
		assertEquals(build, AttachmentCodecs.BUILD.encodeStart(JsonOps.INSTANCE, build)
			.flatMap(json -> AttachmentCodecs.BUILD.parse(JsonOps.INSTANCE, json)).getOrThrow());
	}
}
