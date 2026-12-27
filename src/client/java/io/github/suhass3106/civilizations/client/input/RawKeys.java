package io.github.suhass3106.civilizations.client.input;

import com.mojang.blaze3d.platform.InputConstants;

public final class RawKeys {
	public static final int ROTATE = InputConstants.KEY_R;
	public static final int CONFIRM = InputConstants.KEY_RETURN;
	public static final int CANCEL = InputConstants.KEY_BACKSPACE;

	public static final int ROYAL = InputConstants.KEY_J;
	public static final int RELOAD = InputConstants.KEY_R;
	public static final int SQUAD_STATS = InputConstants.KEY_K;
	public static final int AIRCRAFT_VIEW = InputConstants.KEY_V;
	public static final int LEAVE_AIRCRAFT = InputConstants.KEY_G;
	public static final int LOOK_AROUND = InputConstants.KEY_LALT;
	public static final int NEXT_SEAT = InputConstants.KEY_B;
	public static final int SEAT_YES = InputConstants.KEY_Y;
	public static final int SEAT_NO = InputConstants.KEY_N;
	public static final int[] SEATS = {
		InputConstants.KEY_1, InputConstants.KEY_2, InputConstants.KEY_3,
		InputConstants.KEY_4, InputConstants.KEY_5, InputConstants.KEY_6,
		InputConstants.KEY_7, InputConstants.KEY_8, InputConstants.KEY_9
	};

	private RawKeys() {
	}
}
