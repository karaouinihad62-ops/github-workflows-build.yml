package com.notunanancyowen.spears.client;

import com.notunanancyowen.spears.items.SpearItem;
import net.minecraft.util.math.MathHelper;

public final class ChargeAnimation {
    public final float raise, raiseStart, raiseMiddle, raiseEnd, sway, lower, raiseBack, swaySlow, swayFast;

    private static float progress(float value, float start, float end) {
        return MathHelper.clamp((value - start) / (end - start), 0F, 1F);
    }

    public ChargeAnimation(SpearItem spear, float ticks) {
        int delay = spear.delayTicks();
        int dismount = delay + spear.dismountTicks();
        int knockback = delay + spear.knockbackTicks();
        int damage = delay + spear.damageTicks();
        raise = progress(ticks, 0, delay);
        raiseStart = progress(raise, 0F, 0.5F);
        raiseMiddle = progress(raise, 0.5F, 0.8F);
        raiseEnd = progress(raise, 0.8F, 1F);
        sway = progress(ticks, dismount, knockback);
        float p = progress(ticks, knockback, damage - 5);
        if (p > 0F && p < 1F) {
            double wave = Math.sin((20.0 * p - 11.125) * Math.PI * 4.0 / 9.0);
            p = p < 0.5F ? (float) (-(Math.pow(2.0, 20.0 * p - 10.0) * wave) / 2.0)
                    : (float) (Math.pow(2.0, -20.0 * p + 10.0) * wave / 2.0 + 1.0);
        }
        lower = 1F - p * p * p;
        raiseBack = progress(ticks, damage - 5, damage);
        float r = 2F * (float) Math.sqrt(1F + (1F - sway) * (1F - sway)) - 2F * (float) (1.0 - Math.sqrt(1.0 - sway * sway));
        float intensity = MathHelper.clamp((1F - ticks / Math.max(Math.max(dismount, knockback), damage)) * 20F, 0F, 1F) * (2.9F - r);
        swaySlow = MathHelper.sin(ticks * 19F * (float) (Math.PI / 180.0)) * intensity;
        swayFast = MathHelper.sin(ticks * 30F * (float) (Math.PI / 180.0)) * intensity;
    }

    /** Jab curve shared by first and third person: returns {windUp, thrust, recover}. */
    public static float[] stab(float swing) {
        float g = -(MathHelper.cos((float) Math.PI * progress(swing, 0F, 0.05F)) - 1F) / 2F;
        float h = progress(swing, 0.05F, 0.2F);
        float j = progress(swing, 0.4F, 1F);
        if (j > 0F && j < 1F) {
            j = j < 0.5F ? (float) (Math.pow(2.0, 20.0 * j - 10.0) / 2.0)
                    : (float) ((2.0 - Math.pow(2.0, -20.0 * j + 10.0)) / 2.0);
        }
        return new float[]{g, h * h, j};
    }

    /** Short recoil after a charge hit. */
    public static float recoil(float time) {
        float inverse = 1F - progress(time, 1F, 3F);
        float out = 1F - inverse * inverse * inverse * inverse;
        return 0.4F * (out + (MathHelper.cos((float) Math.PI * progress(time, 3F, 10F)) - 1F) / 2F);
    }
}
