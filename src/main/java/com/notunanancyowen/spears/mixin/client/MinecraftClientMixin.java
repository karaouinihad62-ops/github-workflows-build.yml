package com.notunanancyowen.spears.mixin.client;

import com.notunanancyowen.spears.Spears;
import com.notunanancyowen.spears.items.SpearItem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Shadow public ClientPlayerEntity player;

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void spears$attack(CallbackInfo ci) {
        if (player == null || player.isSpectator() || !(player.getMainHandStack().getItem() instanceof SpearItem)) return;
        ci.cancel();
        if (player.getAttackCooldownProgress(0F) < 1F) return;
        ClientPlayNetworking.send(Spears.STAB_PACKET, PacketByteBufs.empty());
        player.swingHand(Hand.MAIN_HAND);
        player.resetLastAttackedTicks();
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void spears$noMining(boolean breaking, CallbackInfo ci) {
        if (player != null && player.getMainHandStack().getItem() instanceof SpearItem) ci.cancel();
    }
}
