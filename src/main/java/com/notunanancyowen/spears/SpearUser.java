package com.notunanancyowen.spears;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;

public interface SpearUser {
    float spears$timeSinceHit(float tickDelta);
    boolean spears$tryStartCooldown(Entity target, int ticks);
    int spears$countSpearedMobs();
    boolean spears$pierce(EquipmentSlot slot, Entity target, float damage, boolean dealDamage, boolean knockback, boolean dismount);
}
