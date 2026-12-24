package io.github.suhass3106.civilizations.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.CalibrationCodec;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration;
import io.github.suhass3106.civilizations.sim.military.battle.Calibration.Values;
import io.github.suhass3106.civilizations.sim.military.battle.Ground;
import io.github.suhass3106.civilizations.sim.military.type.WeaponClass;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CalibrationToolTest {
	private static final Path DEFAULT = Path.of("src/main/resources/data/civilizations/civ_calibration/default.json");

	@TempDir
	Path folder;

	private void write(String weapon, double distance, int attacks, int hits) throws IOException {
		List<String> lines = new ArrayList<>();
		lines.add("tick,weapon_class,distance,ground,hit,damage,blocked,stopped_by_protection");
		for (int i = 0; i < attacks; i++) {
			lines.add(i + "," + weapon + "," + distance + ",OPEN," + (i < hits) + ",1.0,false,false");
		}
		Files.write(folder.resolve(weapon + ".csv"), lines);
	}

	private static Values open(String json, WeaponClass weaponClass) {
		return new Calibration(CalibrationCodec.CALIBRATION.parse(JsonOps.INSTANCE, JsonParser.parseString(json))
			.getOrThrow(), message -> { }).of(weaponClass, Ground.OPEN);
	}

	@Test
	void toolReadsTheCsvOfPlan2a() throws IOException {
		write("BOW", 10.4, 10, 4);
		String before = Files.readString(DEFAULT);
		String after = CalibrationTool.calibrate(folder, before);
		assertEquals(0.4, open(after, WeaponClass.BOW).hitChance().get(2));
		assertEquals(open(before, WeaponClass.BOW).hitChance().get(1), open(after, WeaponClass.BOW).hitChance().get(1));
	}

	@Test
	void shieldShareCountsOnlyHitsThatAShieldCouldStop() throws IOException {
		List<String> lines = new ArrayList<>();
		lines.add("tick,weapon_class,distance,ground,hit,damage,blocked,stopped_by_protection,shield");
		for (int i = 0; i < 20; i++) {
			lines.add(i + ",BOW,7.0,OPEN,true,1.0," + (i < 5) + ",false,true");
			lines.add(i + ",BOW,7.0,OPEN,true,0.0,false,true,true");
			lines.add(i + ",BOW,7.0,OPEN,true,1.0,false,false,false");
		}
		Files.write(folder.resolve("bow.csv"), lines);
		String after = CalibrationTool.calibrate(folder, Files.readString(DEFAULT));
		assertEquals(0.25, open(after, WeaponClass.BOW).shieldShare());
	}

	@Test
	void logWithoutShieldsKeepsTheShieldShare() throws IOException {
		write("BOW", 7, 50, 21);
		String before = Files.readString(DEFAULT);
		assertEquals(open(before, WeaponClass.BOW).shieldShare(),
			open(CalibrationTool.calibrate(folder, before), WeaponClass.BOW).shieldShare());
	}

	@Test
	void sameInputGivesTheSameFile() throws IOException {
		write("BOW", 7, 50, 21);
		write("SWORD", 1, 50, 50);
		String first = CalibrationTool.calibrate(folder, Files.readString(DEFAULT));
		assertEquals(first, CalibrationTool.calibrate(folder, first));
	}
}
