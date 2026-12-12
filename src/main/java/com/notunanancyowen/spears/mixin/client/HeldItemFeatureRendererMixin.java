package com.notunanancyowen.spears.mixin.client;

import com.notunanancyowen.spears.client.ChargeAnimation;
import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemFeatureRenderer.class)
public abstract class HeldItemFeatureRendererMixin {
    @Inject(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformation$Mode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"))
    private void spears$thirdPerson(LivingEntity entity, ItemStack stack, ModelTransformation.Mode mode, Arm arm, MatrixStack matrices,
                                    VertexConsumerProvider vertexConsumers, int light, CallbackInfo ci) {
        if (!(stack.getItem() instanceof SpearItem) || !entity.isUsingItem() || entity.getActiveItem() != stack) return;
        float tickDelta = MinecraftClient.getInstance().getTickDelta();
        ChargeAnimation a = new ChargeAnimation((SpearItem) stack.getItem(),
                stack.getMaxUseTime() - (entity.getItemUseTimeLeft() - tickDelta + 1F));
        int side = arm == Arm.RIGHT ? 1 : -1;
        matrices.translate(0.0, 0.0, 0.125);
        matrices.multiply(Vec3f.NEGATIVE_X.getDegreesQuaternion((a.raise - a.raiseBack) * 70F));
        matrices.multiply(Vec3f.POSITIVE_Y.getDegreesQuaternion((a.raise - a.sway) * side * 90F));
        matrices.translate(0.0, 0.0, -0.125);
    }
}
