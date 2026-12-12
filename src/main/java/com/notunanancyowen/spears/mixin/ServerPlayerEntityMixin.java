package com.notunanancyowen.spears.mixin;

import com.notunanancyowen.spears.MovementTracker;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin implements MovementTracker {
    @Unique private Vec3d spears$lastPos;
    @Unique private Vec3d spears$movement = Vec3d.ZERO;

    // Server-side player velocity is unreliable, so measure the position change (also works while riding).
    @Inject(method = "playerTick", at = @At("HEAD"))
    private void spears$trackMovement(CallbackInfo ci) {
        Vec3d pos = ((ServerPlayerEntity) (Object) this).getPos();
        Vec3d delta = spears$lastPos == null ? Vec3d.ZERO : pos.subtract(spears$lastPos);
        spears$movement = delta.lengthSquared() > 16 ? Vec3d.ZERO : delta; // ignore teleports
        spears$lastPos = pos;
    }

    @Override
    public Vec3d spears$getMovement() {
        return spears$movement;
    }
}
