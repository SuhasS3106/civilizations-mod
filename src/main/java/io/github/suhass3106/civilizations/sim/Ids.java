package io.github.suhass3106.civilizations.sim;

public final class Ids {
	private Ids() {
	}

	public static String path(String id) {
		return id.substring(id.indexOf(':') + 1);
	}

	public static String folder(String templateId) {
		int slash = templateId.indexOf('/');
		return slash < 0 ? templateId : templateId.substring(0, slash);
	}
}
