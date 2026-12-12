package com.notunanancyowen.spears.mixin;

import com.notunanancyowen.spears.Spears;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PiglinEntity.class)
public abstract class PiglinEntityMixin {
    @Inject(method = "makeInitialWeapon", at = @At("RETURN"), cancellable = true)
    private void spears$goldSpear(CallbackInfoReturnable<ItemStack> cir) {
        if (cir.getReturnValue().getItem() == Items.GOLDEN_SWORD && ((PiglinEntity) (Object) this).getRandom().nextInt(10) == 0) {
            cir.setReturnValue(new ItemStack(Spears.GOLDEN_SPEAR));
        }
    }
}
