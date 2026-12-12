package com.notunanancyowen.spears.mixin.client;

import com.notunanancyowen.spears.SpearUser;
import com.notunanancyowen.spears.client.ChargeAnimation;
import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Shadow public abstract void renderItem(LivingEntity entity, ItemStack stack, ModelTransformation.Mode mode, boolean leftHanded,
                                            MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light);

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void spears$render(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress,
                               ItemStack item, float equipProgress, MatrixStack matrices, VertexConsumerProvider vertexConsumers,
                               int light, CallbackInfo ci) {
        if (!(item.getItem() instanceof SpearItem)) return;
        ci.cancel();
        Arm arm = hand == Hand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean right = arm == Arm.RIGHT;
        int side = right ? 1 : -1;
        boolean charging = player.isUsingItem() && player.getActiveHand() == hand;

        matrices.push();
        // vanilla equip offset (skipped while attacking so the jab does not dip)
        float equip = charging || swingProgress > 0F ? 0F : equipProgress;
        matrices.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
        if (charging) {
            float ticks = item.getMaxUseTime() - (player.getItemUseTimeLeft() - tickDelta + 1F);
            ChargeAnimation a = new ChargeAnimation((SpearItem) item.getItem(), ticks);
            matrices.translate(
                    side * (a.raise * 0.15F - a.raiseEnd * 0.05F - a.sway * 0.1F + a.swaySlow * 0.005F),
                    -a.raise * 0.075F + a.raiseMiddle * 0.075F + a.swayFast * 0.01F,
                    a.raiseStart * 0.05F - a.raiseEnd * 0.05F + a.swaySlow * 0.005F);
            float f = a.raise;
            if (f < 0.5F) {
                f = 4F * f * f * (7.189819F * f - 2.5949094F) / 2F;
            } else {
                float g = 2F * f - 2F;
                f = (g * g * (3.5949094F * g + 2.5949094F) + 2F) / 2F;
            }
            matrices.translate(0.0, 0.1, 0.0);
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-65F * f - 35F * (1F - a.lower) + 100F * a.raiseBack - 0.5F * a.swayFast));
            matrices.translate(0.0, -0.1, 0.0);
            float turn = Math.max(0F, Math.min(1F, (a.raise - 0.5F) / 0.05F));
            matrices.translate(side * 0.15, 0.0, 0.0);
            matrices.multiply(Vec3f.NEGATIVE_Y.getDegreesQuaternion(side * (-90F * turn + 90F * a.sway + 2F * a.swaySlow)));
            matrices.translate(-side * 0.15, 0.0, 0.0);
            matrices.translate(0.0, -ChargeAnimation.recoil(((SpearUser) player).spears$timeSinceHit(tickDelta)), 0.0);
        } else if (swingProgress > 0F) {
            float[] s = ChargeAnimation.stab(swingProgress);
            float g = s[0], h = s[1], j = s[2];
            matrices.translate(j * 0.1F * (g - h), -0.075F * (g - j), 0.65F * (g - h));
            matrices.multiply(Vec3f.POSITIVE_X.getDegreesQuaternion(-70F * (g - j)));
            matrices.translate(0.0, 0.0, -0.25 * (j - h));
        }
        renderItem(player, item, right ? ModelTransformation.Mode.FIRST_PERSON_RIGHT_HAND : ModelTransformation.Mode.FIRST_PERSON_LEFT_HAND,
                !right, matrices, vertexConsumers, light);
        matrices.pop();
    }
}
