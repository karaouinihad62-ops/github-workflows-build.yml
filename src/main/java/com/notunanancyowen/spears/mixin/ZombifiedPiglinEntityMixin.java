package com.notunanancyowen.spears.mixin;

import com.notunanancyowen.spears.Spears;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.LocalDifficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ZombifiedPiglinEntity.class)
public abstract class ZombifiedPiglinEntityMixin {
    @Inject(method = "initEquipment", at = @At("TAIL"))
    private void spears$goldSpear(LocalDifficulty difficulty, CallbackInfo ci) {
        ZombifiedPiglinEntity me = (ZombifiedPiglinEntity) (Object) this;
        if (me.getRandom().nextInt(20) == 0) me.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Spears.GOLDEN_SPEAR));
    }
}
