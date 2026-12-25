package io.github.suhass3106.civilizations.sim.construction;

public record Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
		int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay, int gunsmiths,
		int soldiers, int healsPerDay, long lightAmmunitionPerDay) {
	public static final Effects NONE = new Effects(0, 0, 0, 0, false, 0, 0, null, 0, 0);

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay, int gunsmiths) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay,
			refinesPerDay, powderPerDay, gunsmiths, 0, 0, 0);
	}

	public static Effects camp(int soldiers, int healsPerDay, long lightAmmunitionPerDay) {
		return new Effects(0, 0, 0, 0, false, 0, 0, null, 0, 0, 0, 0, soldiers, healsPerDay, lightAmmunitionPerDay);
	}

	public Effects(int beds, int jobSlots, int foodPerDay, int buildRadius, boolean seatOfGovernment, int storage,
			int staff, String produces, long producesPerDay, long refinesPerDay, long powderPerDay) {
		this(beds, jobSlots, foodPerDay, buildRadius, seatOfGovernment, storage, staff, produces, producesPerDay,
			refinesPerDay, powderPerDay, 0);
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
