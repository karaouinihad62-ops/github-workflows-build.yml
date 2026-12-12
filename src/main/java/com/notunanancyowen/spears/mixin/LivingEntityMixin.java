package com.notunanancyowen.spears.mixin;

import com.notunanancyowen.spears.SpearUser;
import com.notunanancyowen.spears.Spears;
import com.notunanancyowen.spears.items.SpearItem;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityGroup;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements SpearUser {
    @Unique private long spears$lastHit = -1L;
    @Unique private Object2LongMap<Entity> spears$cooldowns;

    @Inject(method = "getHandSwingDuration", at = @At("HEAD"), cancellable = true)
    private void spears$swingDuration(CallbackInfoReturnable<Integer> cir) {
        LivingEntity me = (LivingEntity) (Object) this;
        if (!(me.getMainHandStack().getItem() instanceof SpearItem)) return;
        int swing = ((SpearItem) me.getMainHandStack().getItem()).swingTicks;
        if (StatusEffectUtil.hasHaste(me)) {
            swing -= 1 + StatusEffectUtil.getHasteAmplifier(me);
        } else if (me.hasStatusEffect(StatusEffects.MINING_FATIGUE)) {
            swing += (1 + me.getStatusEffect(StatusEffects.MINING_FATIGUE).getAmplifier()) * 2;
        }
        cir.setReturnValue(swing);
    }

    @Inject(method = "setCurrentHand", at = @At("TAIL"))
    private void spears$startCharge(Hand hand, CallbackInfo ci) {
        LivingEntity me = (LivingEntity) (Object) this;
        if (spears$cooldowns == null && me.getActiveItem().getItem() instanceof SpearItem) {
            spears$cooldowns = new Object2LongOpenHashMap<>();
        }
    }

    @Inject(method = "clearActiveItem", at = @At("HEAD"))
    private void spears$endCharge(CallbackInfo ci) {
        spears$cooldowns = null;
    }

    @Inject(method = "handleStatus", at = @At("HEAD"), cancellable = true)
    private void spears$kineticStatus(byte status, CallbackInfo ci) {
        if (status == Spears.KINETIC_HIT_STATUS) {
            spears$lastHit = ((LivingEntity) (Object) this).world.getTime();
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void spears$tickCooldowns(CallbackInfo ci) {
        if (spears$cooldowns == null || ((LivingEntity) (Object) this).world.isClient) return;
        for (Object2LongMap.Entry<Entity> entry : spears$cooldowns.object2LongEntrySet()) {
            Entity target = entry.getKey();
            if (!(target instanceof LivingEntity) || ((LivingEntity) target).hurtTime == 0) {
                entry.setValue(entry.getLongValue() - 1);
            }
        }
    }

    @Override
    public float spears$timeSinceHit(float tickDelta) {
        return spears$lastHit < 0 ? 0F : ((LivingEntity) (Object) this).world.getTime() - spears$lastHit + tickDelta;
    }

    @Override
    public boolean spears$tryStartCooldown(Entity target, int ticks) {
        if (spears$cooldowns == null) return false;
        long now = ((LivingEntity) (Object) this).world.getTime();
        boolean ready = !spears$cooldowns.containsKey(target) || now - spears$cooldowns.getLong(target) >= ticks;
        spears$cooldowns.put(target, now);
        return ready;
    }

    @Override
    public int spears$countSpearedMobs() {
        return spears$cooldowns == null ? 0 : spears$cooldowns.size();
    }

    @Override
    public boolean spears$pierce(EquipmentSlot slot, Entity target, float damage, boolean dealDamage, boolean knockback, boolean dismount) {
        LivingEntity me = (LivingEntity) (Object) this;
        if (!(me.world instanceof ServerWorld)) return false;
        PlayerEntity player = me instanceof PlayerEntity ? (PlayerEntity) me : null;
        ItemStack stack = me.getEquippedStack(slot);
        float bonus = EnchantmentHelper.getAttackDamage(stack,
                target instanceof LivingEntity ? ((LivingEntity) target).getGroup() : EntityGroup.DEFAULT);
        float charge = player == null || me.isUsingItem() ? 1F : player.getAttackCooldownProgress(0.5F);
        float amount = player == null ? damage + bonus : charge * (damage + bonus);
        float healthBefore = target instanceof LivingEntity ? ((LivingEntity) target).getHealth() : 0F;
        DamageSource source = player != null ? DamageSource.player(player) : DamageSource.mob(me);
        boolean damaged = dealDamage && target.damage(source, amount);
        boolean pushed = false;
        if (knockback && target instanceof LivingEntity) {
            float strength = EnchantmentHelper.getKnockback(me) + 0.4F;
            if (me.getAttributes().hasAttribute(EntityAttributes.GENERIC_ATTACK_KNOCKBACK)) {
                strength += (float) me.getAttributeValue(EntityAttributes.GENERIC_ATTACK_KNOCKBACK);
            }
            ((LivingEntity) target).takeKnockback(strength, me.getX() - target.getX(), me.getZ() - target.getZ());
            target.velocityModified = true;
            pushed = true;
        }
        boolean dismounted = false;
        if (dismount && target.hasVehicle()) {
            target.stopRiding();
            dismounted = true;
        }
        if (!damaged && !pushed && !dismounted) return false;
        me.onAttacking(target);
        if (damaged) {
            EnchantmentHelper.onTargetDamaged(me, target);
            int fire = EnchantmentHelper.getFireAspect(me);
            if (fire > 0) target.setOnFireFor(fire * 4);
        }
        if (player == null) return true;

        if (bonus > 0F) player.addEnchantedHitParticles(target);
        Entity hitEntity = target instanceof EnderDragonPart ? ((EnderDragonPart) target).owner : target;
        if (damaged && !stack.isEmpty() && hitEntity instanceof LivingEntity) {
            stack.postHit((LivingEntity) hitEntity, player);
        }
        if (target instanceof LivingEntity) {
            float dealt = healthBefore - ((LivingEntity) target).getHealth();
            player.increaseStat(Stats.DAMAGE_DEALT, Math.round(dealt * 10F));
            if (dealt > 2F) {
                ((ServerWorld) me.world).spawnParticles(ParticleTypes.DAMAGE_INDICATOR,
                        target.getX(), target.getBodyY(0.5), target.getZ(), (int) (dealt * 0.5F), 0.1, 0.0, 0.1, 0.2);
            }
        }
        player.addExhaustion(0.1F);
        return true;
    }
}
