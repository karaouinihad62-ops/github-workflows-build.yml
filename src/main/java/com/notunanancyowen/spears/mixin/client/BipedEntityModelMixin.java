package com.notunanancyowen.spears.mixin.client;

import com.notunanancyowen.spears.client.ChargeAnimation;
import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin<T extends LivingEntity> {
    @Shadow public ModelPart rightArm;
    @Shadow public ModelPart leftArm;
    @Shadow public ModelPart head;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void spears$pose(T entity, float limbAngle, float limbDistance, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (entity.isUsingItem() && entity.getActiveItem().getItem() instanceof SpearItem) {
            SpearItem spear = (SpearItem) entity.getActiveItem().getItem();
            Arm arm = entity.getActiveHand() == Hand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
            ModelPart used = arm == Arm.RIGHT ? rightArm : leftArm;
            float ticks = entity.getItemUseTime() + MinecraftClient.getInstance().getTickDelta();
            ChargeAnimation a = new ChargeAnimation(spear, ticks);
            used.yaw = MathHelper.clamp(head.yaw, -1.3F, 1.3F) * a.raise;
            used.pitch += head.pitch * 0.5F * a.raise - (float) (Math.PI / 6) * a.raise;
            used.pitch += (float) (Math.PI / 180) * (-40F * a.raiseStart + 30F * a.raiseMiddle + 20F * a.raiseEnd
                    - 20F * a.lower + 10F * a.raiseBack + 0.6F * a.swaySlow);
        } else if (handSwing() > 0F && entity.getMainHandStack().getItem() instanceof SpearItem) {
            ModelPart used = entity.getMainArm() == Arm.RIGHT ? rightArm : leftArm;
            float[] s = ChargeAnimation.stab(handSwing());
            used.pitch = -0.3F + (90F * s[0] - 120F * s[1] + 30F * s[2]) * ((float) Math.PI / 180F);
            used.yaw = head.yaw * (s[1] - s[2]);
        }
    }

    private float handSwing() {
        return ((net.minecraft.client.render.entity.model.EntityModel<?>) (Object) this).handSwingProgress;
    }
}
