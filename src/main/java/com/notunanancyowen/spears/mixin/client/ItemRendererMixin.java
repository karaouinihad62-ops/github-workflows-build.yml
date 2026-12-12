package com.notunanancyowen.spears.mixin.client;

import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.item.ItemModels;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.item.ItemStack;
import net.minecraft.util.registry.Registry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Flat sprite in GUI/ground/frames, long model when held. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Shadow @Final private ItemModels models;

    @ModifyVariable(method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformation$Mode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V",
            at = @At("HEAD"), argsOnly = true)
    private BakedModel spears$heldModel(BakedModel model, ItemStack stack, ModelTransformation.Mode mode) {
        if (!(stack.getItem() instanceof SpearItem)) return model;
        String path = Registry.ITEM.getId(stack.getItem()).getPath();
        boolean flat = mode == ModelTransformation.Mode.GUI || mode == ModelTransformation.Mode.GROUND || mode == ModelTransformation.Mode.FIXED;
        return models.getModelManager().getModel(new ModelIdentifier("minecraft:" + path + (flat ? "" : "_in_hand") + "#inventory"));
    }
}
