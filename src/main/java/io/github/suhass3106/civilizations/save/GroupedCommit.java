package io.github.suhass3106.civilizations.save;

import java.io.IOException;

public interface GroupedCommit {
	boolean civilizations$hasChanges();

	void civilizations$commit() throws IOException;
}
