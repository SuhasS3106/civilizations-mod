package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.AttachmentCodecs;
import io.github.suhass3106.civilizations.persist.GunsmithCodecs;
import io.github.suhass3106.civilizations.sim.military.gun.Attachment;
import io.github.suhass3106.civilizations.sim.military.gun.GunPlan;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithShop;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class GunDefinitions extends SimplePreparableReloadListener<GunDefinitions.Loaded> {
	public static final String ID = "guns";

	public record Loaded(List<Attachment> attachments, List<GunPlan> plans, List<GunsmithShop> shops) {
	}

	private volatile Loaded loaded = new Loaded(List.of(), List.of(), List.of());

	public GunsmithShop shop() {
		return loaded.shops().isEmpty() ? GunsmithShop.NONE : loaded.shops().getFirst();
	}

	public Optional<Attachment> attachment(String id) {
		return loaded.attachments().stream().filter(attachment -> attachment.id().equals(id)).findFirst();
	}

	public Optional<GunPlan> plan(String weaponId) {
		return loaded.plans().stream().filter(plan -> plan.weaponId().equals(weaponId)).findFirst();
	}

	public List<Attachment> attachments() {
		return loaded.attachments();
	}

	public List<GunPlan> plans() {
		return loaded.plans();
	}

	@Override
	protected Loaded prepare(ResourceManager resources, ProfilerFiller profiler) {
		return new Loaded(
			MilitaryDefinitions.read(resources, "civ_attachment", AttachmentCodecs.ATTACHMENT, Attachment::id,
				Identifier::toString),
			MilitaryDefinitions.read(resources, "civ_gun_plan", AttachmentCodecs.PLAN, GunPlan::weaponId,
				Identifier::toString),
			MilitaryDefinitions.read(resources, "civ_gunsmith", GunsmithCodecs.SHOP, GunsmithShop::id,
				Identifier::toString));
	}

	@Override
	protected void apply(Loaded prepared, ResourceManager resources, ProfilerFiller profiler) {
		loaded = prepared;
	}
}
