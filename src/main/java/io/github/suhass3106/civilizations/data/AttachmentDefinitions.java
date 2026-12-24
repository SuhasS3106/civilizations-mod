package io.github.suhass3106.civilizations.data;

import io.github.suhass3106.civilizations.persist.AttachmentCodecs;
import io.github.suhass3106.civilizations.sim.military.gun.Attachment;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class AttachmentDefinitions extends SimplePreparableReloadListener<List<Attachment>> {
	public static final String ID = "attachments";

	private volatile Map<String, Attachment> attachments = Map.of();

	public Optional<Attachment> get(String id) {
		return Optional.ofNullable(attachments.get(id));
	}

	public Collection<Attachment> all() {
		return attachments.values();
	}

	@Override
	protected List<Attachment> prepare(ResourceManager resources, ProfilerFiller profiler) {
		return MilitaryDefinitions.read(resources, "civ_attachment", AttachmentCodecs.ATTACHMENT, Attachment::id,
			Identifier::toString);
	}

	@Override
	protected void apply(List<Attachment> loaded, ResourceManager resources, ProfilerFiller profiler) {
		Map<String, Attachment> byId = new TreeMap<>();
		loaded.forEach(attachment -> byId.put(attachment.id(), attachment));
		attachments = byId;
	}
}
