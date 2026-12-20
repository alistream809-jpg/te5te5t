package com.schoolescape.client;

import com.schoolescape.SchoolNpc;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Humanoid model with idle breathing, talking gestures and a sitting pose. */
public class NpcModel extends HumanoidModel<SchoolNpc> {
    public NpcModel(ModelPart root) { super(root); }

    @Override
    public void setupAnim(SchoolNpc e, float limbSwing, float limbSwingAmount, float age, float yaw, float pitch) {
        super.setupAnim(e, limbSwing, limbSwingAmount, age, yaw, pitch);
        // idle breathing
        rightArm.zRot += Mth.cos(age * 0.09F) * 0.05F + 0.05F;
        leftArm.zRot -= Mth.cos(age * 0.09F) * 0.05F + 0.05F;
        if (e.isSitting()) {
            rightLeg.xRot = -1.4137167F; rightLeg.yRot = 0.31415927F; rightLeg.zRot = 0.07853982F;
            leftLeg.xRot = -1.4137167F; leftLeg.yRot = -0.31415927F; leftLeg.zRot = -0.07853982F;
            // writing at the desk
            rightArm.xRot = -1.0F + Mth.sin(age * 0.4F) * 0.05F;
            leftArm.xRot = -0.9F;
            rightArm.yRot = -0.2F; leftArm.yRot = 0.2F;
        }
        if (e.isTalking()) {
            rightArm.xRot = -0.9F + Mth.sin(age * 0.35F) * 0.35F;
            rightArm.zRot += 0.1F;
            head.xRot += Mth.sin(age * 0.5F) * 0.06F;
        }
    }
}
