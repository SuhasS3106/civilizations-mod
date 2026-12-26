package io.github.suhass3106.civilizations.client.craft;

import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

public final class CraftParts3d {
	public enum Part {
		TURRET,
		BARREL,
		WHEELS,
		TRACKS,
		PROPELLER,
		ROTOR,
		RUDDER,
		GEAR
	}

	public static final AnimationDefinition STATIC = AnimationDefinition.Builder.withLength(1.0F).looping().build();

	private CraftParts3d() {
	}

	public static LayerDefinition fieldGun() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
			.addBox(-8.0F, 16.0F, -12.0F, 16.0F, 6.0F, 24.0F, CubeDeformation.NONE), PartPose.ZERO);
		root.addOrReplaceChild("wheels", CubeListBuilder.create().texOffs(0, 30)
			.addBox(-11.0F, 16.0F, -4.0F, 3.0F, 8.0F, 8.0F, CubeDeformation.NONE)
			.addBox(8.0F, 16.0F, -4.0F, 3.0F, 8.0F, 8.0F, CubeDeformation.NONE), PartPose.ZERO);
		PartDefinition turret = root.addOrReplaceChild("turret", CubeListBuilder.create().texOffs(24, 30)
			.addBox(-5.0F, 10.0F, -6.0F, 10.0F, 6.0F, 12.0F, CubeDeformation.NONE), PartPose.ZERO);
		turret.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0, 48)
			.addBox(-2.0F, 11.0F, 6.0F, 4.0F, 4.0F, 22.0F, CubeDeformation.NONE), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition armouredVehicle(boolean hasTurret) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
			.addBox(-14.0F, 10.0F, -24.0F, 28.0F, 10.0F, 48.0F, CubeDeformation.NONE), PartPose.ZERO);
		root.addOrReplaceChild("tracks", CubeListBuilder.create().texOffs(0, 30)
			.addBox(-18.0F, 14.0F, -26.0F, 4.0F, 10.0F, 52.0F, CubeDeformation.NONE)
			.addBox(14.0F, 14.0F, -26.0F, 4.0F, 10.0F, 52.0F, CubeDeformation.NONE), PartPose.ZERO);
		if (hasTurret) {
			PartDefinition turret = root.addOrReplaceChild("turret", CubeListBuilder.create().texOffs(0, 16)
				.addBox(-10.0F, 2.0F, -10.0F, 20.0F, 8.0F, 22.0F, CubeDeformation.NONE), PartPose.ZERO);
			turret.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0, 48)
				.addBox(-2.0F, 4.0F, 12.0F, 4.0F, 4.0F, 28.0F, CubeDeformation.NONE), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition aircraft(boolean jet) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
			.addBox(-6.0F, 10.0F, -28.0F, 12.0F, 10.0F, 56.0F, CubeDeformation.NONE)
			.addBox(-44.0F, 14.0F, -6.0F, 88.0F, 2.0F, 16.0F, CubeDeformation.NONE), PartPose.ZERO);
		root.addOrReplaceChild("rudder", CubeListBuilder.create().texOffs(0, 32)
			.addBox(-1.0F, 2.0F, -28.0F, 2.0F, 10.0F, 10.0F, CubeDeformation.NONE), PartPose.ZERO);
		root.addOrReplaceChild("gear", CubeListBuilder.create().texOffs(24, 32)
			.addBox(-12.0F, 18.0F, 4.0F, 3.0F, 6.0F, 3.0F, CubeDeformation.NONE)
			.addBox(9.0F, 18.0F, 4.0F, 3.0F, 6.0F, 3.0F, CubeDeformation.NONE), PartPose.ZERO);
		if (!jet) {
			root.addOrReplaceChild("propeller", CubeListBuilder.create().texOffs(0, 48)
				.addBox(-10.0F, 14.0F, 28.0F, 20.0F, 2.0F, 2.0F, CubeDeformation.NONE), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition rotorcraft(boolean balloon) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		if (balloon) {
			root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-10.0F, 16.0F, -10.0F, 20.0F, 8.0F, 20.0F, CubeDeformation.NONE)
				.addBox(-18.0F, -32.0F, -18.0F, 36.0F, 36.0F, 36.0F, CubeDeformation.NONE), PartPose.ZERO);
		} else {
			root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-10.0F, 8.0F, -16.0F, 20.0F, 12.0F, 32.0F, CubeDeformation.NONE)
				.addBox(-3.0F, 10.0F, -40.0F, 6.0F, 6.0F, 24.0F, CubeDeformation.NONE), PartPose.ZERO);
			root.addOrReplaceChild("rotor", CubeListBuilder.create().texOffs(0, 44)
				.addBox(-36.0F, 4.0F, -2.0F, 72.0F, 2.0F, 4.0F, CubeDeformation.NONE), PartPose.ZERO);
			root.addOrReplaceChild("rudder", CubeListBuilder.create().texOffs(0, 50)
				.addBox(-1.0F, 4.0F, -42.0F, 2.0F, 10.0F, 6.0F, CubeDeformation.NONE), PartPose.ZERO);
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	public static LayerDefinition ship(boolean carrier, boolean submarine) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		if (submarine) {
			root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-10.0F, 12.0F, -44.0F, 20.0F, 12.0F, 88.0F, CubeDeformation.NONE)
				.addBox(-4.0F, 2.0F, -6.0F, 8.0F, 10.0F, 16.0F, CubeDeformation.NONE), PartPose.ZERO);
		} else if (carrier) {
			root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-24.0F, 8.0F, -64.0F, 48.0F, 16.0F, 128.0F, CubeDeformation.NONE)
				.addBox(14.0F, -6.0F, -12.0F, 8.0F, 14.0F, 24.0F, CubeDeformation.NONE), PartPose.ZERO);
		} else {
			root.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0)
				.addBox(-16.0F, 10.0F, -48.0F, 32.0F, 14.0F, 96.0F, CubeDeformation.NONE), PartPose.ZERO);
			PartDefinition turret = root.addOrReplaceChild("turret", CubeListBuilder.create().texOffs(0, 32)
				.addBox(-8.0F, 2.0F, 10.0F, 16.0F, 8.0F, 16.0F, CubeDeformation.NONE), PartPose.ZERO);
			turret.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(0, 48)
				.addBox(-2.0F, 4.0F, 26.0F, 4.0F, 4.0F, 20.0F, CubeDeformation.NONE), PartPose.ZERO);
		}
		root.addOrReplaceChild("rudder", CubeListBuilder.create().texOffs(24, 48)
			.addBox(-1.0F, 16.0F, -52.0F, 2.0F, 8.0F, 6.0F, CubeDeformation.NONE), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 64);
	}
}
