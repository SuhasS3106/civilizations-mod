package io.github.suhass3106.civilizations.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.SimClock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CivSavedData extends SavedData {
	private static final Logger LOGGER = LoggerFactory.getLogger(CivilizationsMod.MOD_ID);

	static final Codec<CivSavedData> CODEC = StateCodecs.strict(RecordCodecBuilder.create(i -> i.group(
		StateCodecs.STATE.fieldOf("state").forGetter(CivSavedData::state),
		StateCodecs.CLOCK.optionalFieldOf("clock").forGetter(data -> Optional.of(data.clock()))
	).apply(i, (state, clock) -> new CivSavedData(
		state, clock.orElseGet(() -> SimClock.startingAt(state.lastTick))))));

	public static final SavedDataType<CivSavedData> TYPE = new SavedDataType<>(
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "state"),
		CivSavedData::new,
		CODEC,
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private final CivWorldState state;
	private final SimClock clock;

	public CivSavedData() {
		this(new CivWorldState(), new SimClock());
	}

	public CivSavedData(CivWorldState state, SimClock clock) {
		this.state = state;
		this.clock = clock;
	}

	public CivWorldState state() {
		return state;
	}

	public SimClock clock() {
		return clock;
	}

	public static Path saveFile(Path dataFolder) {
		return dataFolder.resolve(TYPE.id().getNamespace()).resolve(TYPE.id().getPath() + ".dat");
	}

	public static CivSavedData load(SavedDataStorage storage, Path dataFolder) {
		CivSavedData existing = storage.get(TYPE);
		if (existing != null) {
			return existing;
		}
		Path file = saveFile(dataFolder);
		if (Files.exists(file)) {
			LOGGER.error("Cannot read the saved civilizations state in {}. The file stays unchanged.", file);
			throw new IllegalStateException("Cannot read the saved civilizations state in " + file
				+ ". Fix or move the file. The mod does not replace it with an empty state.");
		}
		return storage.computeIfAbsent(TYPE);
	}
}
