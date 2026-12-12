package com.notunanancyowen.spears.mixin;

import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the anvil and /enchant accept sword enchantments on spears. */
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {
    @Inject(method = "isAcceptableItem", at = @At("HEAD"), cancellable = true)
    private void spears$accept(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Object self = this;
        if (stack.getItem() instanceof SpearItem && (self == Enchantments.SHARPNESS || self == Enchantments.SMITE
                || self == Enchantments.BANE_OF_ARTHROPODS || self == Enchantments.KNOCKBACK
                || self == Enchantments.LOOTING || self == Enchantments.FIRE_ASPECT)) {
            cir.setReturnValue(true);
        }
    }
}
