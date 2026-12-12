package com.notunanancyowen.spears.mixin;

import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.mob.PathAwareEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MeleeAttackGoal.class)
public abstract class MeleeAttackGoalMixin {
    @Shadow @Final protected PathAwareEntity mob;

    @Inject(method = "getSquaredMaxAttackDistance", at = @At("HEAD"), cancellable = true)
    private void spears$reach(LivingEntity target, CallbackInfoReturnable<Double> cir) {
        if (mob.getMainHandStack().getItem() instanceof SpearItem) {
            cir.setReturnValue(4.5 * 4.5 + target.getWidth());
        }
    }
}
