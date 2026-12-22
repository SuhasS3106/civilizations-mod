package io.github.suhass3106.civilizations.client.citizen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class CitizenModelTest {
	private static ModelPart posed(boolean raisesWeapon, float swing) {
		CitizenModel model = new CitizenModel(CitizenModel.createBodyLayer().bakeRoot());
		CitizenRenderState state = new CitizenRenderState();
		state.raisesWeapon = raisesWeapon;
		state.swing = swing;
		model.setupAnim(state);
		return model.root();
	}

	@Test
	void calmCitizenCrossesTheArms() {
		ModelPart root = posed(false, 0);
		assertTrue(root.getChild("arms").visible);
		assertFalse(root.getChild("right_arm").visible);
		assertFalse(root.getChild("left_arm").visible);
	}

	@Test
	void attackerRaisesTheRightArm() {
		ModelPart root = posed(true, 0);
		assertFalse(root.getChild("arms").visible);
		assertTrue(root.getChild("right_arm").visible);
		assertTrue(root.getChild("left_arm").visible);
		assertTrue(root.getChild("right_arm").xRot < -1.5F);
	}

	@Test
	void swingBringsTheWeaponDown() {
		float raised = posed(true, 0).getChild("right_arm").xRot;
		float down = posed(true, 0.5F).getChild("right_arm").xRot;
		assertEquals(1.9F, down - raised, 0.2F);
	}

	@Test
	void hatlessLayerHasTheSameArms() {
		CitizenModel model = new CitizenModel(CitizenModel.createNoHatLayer().bakeRoot());
		assertTrue(model.root().hasChild("right_arm"));
	}
}
