package io.github.suhass3106.civilizations.sim.military.mind;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public sealed interface SoldierAction {
	ActionKind kind();

	record GetOut() implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.HOLD;
		}
	}

	record FallBack(Vec3d to) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.BACK;
		}
	}

	record Hit(int target) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.ATTACK;
		}
	}

	record Shoot(int target) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.ATTACK;
		}
	}

	record Throw(int target) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.ATTACK;
		}
	}

	record GoToSlot(int target, int slot) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.ATTACK;
		}
	}

	record TakeClaim(int target) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.ATTACK;
		}
	}

	record GoToPlace(Vec3d place) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.HOLD;
		}
	}

	record Watch(double yaw) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.HOLD;
		}
	}

	record Patrol(Vec3d to) implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.HOLD;
		}
	}

	record RaiseShield() implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.BLOCK;
		}
	}

	record ReportTrapped() implements SoldierAction {
		@Override
		public ActionKind kind() {
			return ActionKind.HOLD;
		}
	}
}
