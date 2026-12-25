package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.economy.Recipe;
import java.util.List;

public record Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
		int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay, int gunsmiths,
		int soldiers, int healsPerDay, long lightAmmunitionPerDay, int parking, Works works) {
	public static final Effects NONE = new Effects(0, 0, 0, 0, false, 0, 0, null, 0, 0);

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay, int gunsmiths,
			int soldiers, int healsPerDay, long lightAmmunitionPerDay, int parking) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay,
			refinesPerDay, powderPerDay, gunsmiths, soldiers, healsPerDay, lightAmmunitionPerDay, parking, Works.NONE);
	}

	public Effects with(Works newWorks) {
		return new Effects(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces,
			producesPerDay, refinesPerDay, powderPerDay, gunsmiths, soldiers, healsPerDay, lightAmmunitionPerDay, parking,
			newWorks);
	}

	public List<Recipe> recipes() {
		return works.recipes();
	}

	public boolean storesPowder() {
		return powderPerDay > 0 || works.cartridgesPerDay() > 0 || works.shellsPerDay() > 0;
	}

	public static Effects workshop(int staff, int parking) {
		return new Effects(0, 0, 0, 0, false, 0, staff, null, 0, 0, 0, 0, 0, 0, 0, parking);
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay, int gunsmiths) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay,
			refinesPerDay, powderPerDay, gunsmiths, 0, 0, 0, 0);
	}

	public static Effects camp(int soldiers, int healsPerDay, long lightAmmunitionPerDay) {
		return new Effects(0, 0, 0, 0, false, 0, 0, null, 0, 0, 0, 0, soldiers, healsPerDay, lightAmmunitionPerDay, 0);
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay,
			refinesPerDay, powderPerDay, 0);
	}

	public Effects withoutWork() {
		return new Effects(beds, 0, 0, buildRadius, seatOfGovernment, storage)
			.with(works.runway().map(Works::airfield).orElse(Works.NONE));
	}

	public int workers() {
		return staff + gunsmiths;
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay, long refinesPerDay) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay,
			refinesPerDay, 0);
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay, 0);
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage, int staff) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, null, 0, 0);
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, 0);
	}
}
