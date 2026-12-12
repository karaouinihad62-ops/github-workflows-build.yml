package com.notunanancyowen.spears.mixin.client;

import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerEntityMixin {
    @Shadow public Input input;

    // Cancels the 0.2x "using an item" slowdown while charging.
    @Inject(method = "tickMovement", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z", ordinal = 0, shift = At.Shift.AFTER))
    private void spears$noSlowdown(CallbackInfo ci) {
        ClientPlayerEntity me = (ClientPlayerEntity) (Object) this;
        if (me.isUsingItem() && !me.hasVehicle() && me.getActiveItem().getItem() instanceof SpearItem) {
            input.movementForward *= 5F;
            input.movementSideways *= 5F;
        }
    }
}
