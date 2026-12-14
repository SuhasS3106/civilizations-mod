package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.mixin.GameTestHelperAccessor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;

public final class TestCleanup {
	private static final Map<GameTestInfo, List<Runnable>> ACTIONS =
		Collections.synchronizedMap(new IdentityHashMap<>());

	private TestCleanup() {
	}

	public static void onFinish(GameTestHelper context, Runnable action) {
		GameTestInfo info = ((GameTestHelperAccessor) context).civilizationsGametest$testInfo();
		synchronized (ACTIONS) {
			ACTIONS.computeIfAbsent(info, key -> new ArrayList<>()).add(action);
		}
	}

	public static void run(GameTestInfo info) {
		List<Runnable> actions;
		synchronized (ACTIONS) {
			actions = ACTIONS.remove(info);
		}
		if (actions == null) {
			return;
		}
		for (int i = actions.size() - 1; i >= 0; i--) {
			actions.get(i).run();
		}
	}
}
