package com.notunanancyowen.spears.items;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.notunanancyowen.spears.MovementTracker;
import com.notunanancyowen.spears.SpearUser;
import com.notunanancyowen.spears.Spears;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.item.ItemGroup;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class SpearItem extends ToolItem {
    public final int swingTicks;
    private final float damageMultiplier, delaySeconds, dismountSeconds, dismountSpeed,
            knockbackSeconds, knockbackSpeed, damageSeconds, damageSpeed;
    private final SoundEvent hitSound, attackSound, useSound;
    private final Multimap<EntityAttribute, EntityAttributeModifier> modifiers;

    private static Settings settings(ToolMaterial material) {
        Settings settings = new Settings().group(ItemGroup.COMBAT);
        return material == ToolMaterials.NETHERITE ? settings.fireproof() : settings;
    }

    public SpearItem(ToolMaterial material, int swingTicks, float damageMultiplier, float delaySeconds, float dismountSeconds,
                     float dismountSpeed, float knockbackSeconds, float knockbackSpeed, float damageSeconds, float damageSpeed,
                     SoundEvent hitSound, SoundEvent attackSound, SoundEvent useSound) {
        super(material, settings(material));
        this.swingTicks = swingTicks;
        this.damageMultiplier = damageMultiplier;
        this.delaySeconds = delaySeconds;
        this.dismountSeconds = dismountSeconds;
        this.dismountSpeed = dismountSpeed;
        this.knockbackSeconds = knockbackSeconds;
        this.knockbackSpeed = knockbackSpeed;
        this.damageSeconds = damageSeconds;
        this.damageSpeed = damageSpeed;
        this.hitSound = hitSound;
        this.attackSound = attackSound;
        this.useSound = useSound;
        ImmutableMultimap.Builder<EntityAttribute, EntityAttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(EntityAttributes.GENERIC_ATTACK_DAMAGE, new EntityAttributeModifier(ATTACK_DAMAGE_MODIFIER_ID,
                "Tool modifier", material.getAttackDamage(), EntityAttributeModifier.Operation.ADDITION));
        builder.put(EntityAttributes.GENERIC_ATTACK_SPEED, new EntityAttributeModifier(ATTACK_SPEED_MODIFIER_ID,
                "Tool modifier", 1.0 / (swingTicks * 0.05) - 4.0, EntityAttributeModifier.Operation.ADDITION));
        this.modifiers = builder.build();
    }

    public int delayTicks() { return (int) (delaySeconds * 20); }
    public int dismountTicks() { return (int) (dismountSeconds * 20); }
    public int knockbackTicks() { return (int) (knockbackSeconds * 20); }
    public int damageTicks() { return (int) (damageSeconds * 20); }

    @Override
    public Multimap<EntityAttribute, EntityAttributeModifier> getAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? modifiers : super.getAttributeModifiers(slot);
    }

    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return false;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.damage(1, attacker, e -> e.sendEquipmentBreakStatus(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        play(user, useSound);
        return TypedActionResult.consume(user.getStackInHand(hand));
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000;
    }

    private static void play(LivingEntity entity, SoundEvent sound) {
        if (entity.world instanceof ServerWorld) {
            ((ServerWorld) entity.world).playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, entity.getSoundCategory(), 1F, 1F);
        }
    }

    /** Movement in blocks per second. */
    private static Vec3d movement(Entity entity) {
        if (entity instanceof MovementTracker) {
            return ((MovementTracker) entity).spears$getMovement().multiply(20.0);
        }
        if (entity.hasVehicle()) entity = entity.getRootVehicle();
        return entity.getPos().add(entity.getVelocity()).subtract(entity.prevX, entity.prevY, entity.prevZ).multiply(20.0);
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remaining) {
        if (world.isClient) return;
        int ticks = stack.getMaxUseTime() - remaining - delayTicks();
        if (ticks < 0) return;
        SpearUser spearUser = (SpearUser) user;
        Vec3d look = user.getRotationVector();
        double speed = look.dotProduct(movement(user));
        boolean player = user instanceof PlayerEntity;
        double speedScale = player ? 1.0 : 0.2;
        float reachScale = player ? 1.0F : 0.5F;
        float base = (float) user.getAttributeBaseValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        EquipmentSlot slot = user.getActiveHand() == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
        boolean hit = false;
        for (Entity target : targets(user, reachScale * 2F, reachScale * 4.5F)) {
            if (!spearUser.spears$tryStartCooldown(target, 10)) continue;
            double relative = Math.max(0.0, speed - look.dotProduct(movement(target)));
            boolean dismount = ticks <= dismountTicks() && speed >= dismountSpeed * speedScale;
            boolean knockback = ticks <= knockbackTicks() && speed >= knockbackSpeed * speedScale;
            boolean damage = ticks <= damageTicks() && relative >= damageSpeed * speedScale;
            if (dismount || knockback || damage) {
                hit |= spearUser.spears$pierce(slot, target, base + MathHelper.floor(relative * damageMultiplier), damage, knockback, dismount);
            }
        }
        if (hit) {
            play(user, hitSound);
            world.sendEntityStatus(user, Spears.KINETIC_HIT_STATUS);
            if (user instanceof ServerPlayerEntity) {
                Spears.SPEARED_MOBS.trigger((ServerPlayerEntity) user, spearUser.spears$countSpearedMobs());
            }
        }
    }

    /** Left-click jab, plus the Lunge enchantment. */
    public boolean stab(LivingEntity attacker, EquipmentSlot slot) {
        float damage = (float) attacker.getAttributeValue(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        boolean hit = false;
        for (Entity target : targets(attacker, 2F, 4.5F)) {
            hit |= ((SpearUser) attacker).spears$pierce(slot, target, damage, true, true, false);
        }
        ItemStack stack = attacker.getEquippedStack(slot);
        int lunge = EnchantmentHelper.getLevel(Spears.LUNGE, stack);
        if (lunge > 0
                && (!attacker.isFallFlying() || Spears.option("can_use_lunge_while_gliding", false))
                && (!attacker.isTouchingWater() || Spears.option("can_use_lunge_while_in_water", false))
                && (!(attacker instanceof PlayerEntity) || ((PlayerEntity) attacker).getHungerManager().getFoodLevel() > 5)) {
            Vec3d look = attacker.getRotationVector();
            Vec3d push = new Vec3d(look.x, 0, look.z).normalize().multiply(lunge * 0.458);
            attacker.addVelocity(push.x, 0, push.z);
            attacker.velocityModified = true;
            attacker.velocityDirty = true;
            play(attacker, Spears.LUNGE_SOUND);
            if (attacker instanceof PlayerEntity && !((PlayerEntity) attacker).isCreative() && Spears.option("lunge_hunger_cutoff", true)) {
                ((PlayerEntity) attacker).addExhaustion(lunge * 4F);
            }
            stack.damage(1, attacker, e -> e.sendEquipmentBreakStatus(slot));
        }
        if (hit) play(attacker, hitSound);
        play(attacker, attackSound);
        attacker.swingHand(Hand.MAIN_HAND, false);
        return hit;
    }

    private static boolean canHit(LivingEntity attacker, Entity target) {
        if (!target.collides() || target.isInvulnerable() || !target.isAlive()) return false;
        if (target instanceof PlayerEntity && attacker instanceof PlayerEntity
                && !((PlayerEntity) attacker).shouldDamagePlayer((PlayerEntity) target)) return false;
        return !attacker.isConnectedThroughVehicle(target);
    }

    private static List<Entity> targets(LivingEntity attacker, float minReach, float maxReach) {
        Vec3d look = attacker.getRotationVector();
        Vec3d eye = attacker.getCameraPosVec(1F);
        Vec3d from = eye.add(look.multiply(minReach));
        Vec3d to = eye.add(look.multiply(maxReach + Math.max(0.0, attacker.getVelocity().dotProduct(look))));
        BlockHitResult block = attacker.world.raycast(new RaycastContext(eye, to,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, attacker));
        if (block.getType() != HitResult.Type.MISS) {
            to = block.getPos();
            if (eye.squaredDistanceTo(to) < eye.squaredDistanceTo(from)) return new ArrayList<>();
        }
        Box search = new Box(from.x, from.y, from.z, to.x, to.y, to.z).expand(1.0);
        List<Entity> result = new ArrayList<>();
        for (Entity target : attacker.world.getOtherEntities(attacker, search, e -> canHit(attacker, e))) {
            Box box = target.getBoundingBox().expand(0.25);
            if (box.contains(from) || box.raycast(from, to).isPresent()) result.add(target);
        }
        return result;
    }
}
