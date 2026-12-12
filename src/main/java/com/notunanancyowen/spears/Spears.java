package com.notunanancyowen.spears;

import com.notunanancyowen.spears.criteria.SpearedMobs;
import com.notunanancyowen.spears.enchantments.Lunge;
import com.notunanancyowen.spears.items.SpearItem;
import com.notunanancyowen.spears.mixin.CriteriaAccessor;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.ToolMaterials;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Spears implements ModInitializer {
    public static final Identifier STAB_PACKET = new Identifier("spears", "stab");
    /** Custom entity status. Vanilla 1.16.5 uses 2 for "hurt", so 2 cannot be reused. */
    public static final byte KINETIC_HIT_STATUS = 100;

    public static SoundEvent ATTACK, HIT, USE, WOOD_ATTACK, WOOD_HIT, WOOD_USE, LUNGE_SOUND;
    public static Item WOODEN_SPEAR, STONE_SPEAR, GOLDEN_SPEAR, IRON_SPEAR, DIAMOND_SPEAR, NETHERITE_SPEAR;
    public static Enchantment LUNGE;
    public static SpearedMobs SPEARED_MOBS;
    private static final Properties CONFIG = new Properties();

    public static boolean option(String key, boolean fallback) {
        return Boolean.parseBoolean(CONFIG.getProperty(key, String.valueOf(fallback)).trim());
    }

    @Override
    public void onInitialize() {
        loadConfig();
        ATTACK = sound("item.spear.attack");
        HIT = sound("item.spear.hit");
        USE = sound("item.spear.use");
        WOOD_ATTACK = sound("item.spear_wood.attack");
        WOOD_HIT = sound("item.spear_wood.hit");
        WOOD_USE = sound("item.spear_wood.use");
        LUNGE_SOUND = sound("item.spear.lunge");

        WOODEN_SPEAR = spear("wooden_spear", ToolMaterials.WOOD, 0.65F, 0.7F, 0.75F, 5.0F, 14.0F, 6.0F, 5.1F, 15.0F, 4.6F, WOOD_HIT, WOOD_ATTACK, WOOD_USE);
        STONE_SPEAR = spear("stone_spear", ToolMaterials.STONE, 0.75F, 0.82F, 0.7F, 4.5F, 10.0F, 5.5F, 5.1F, 13.75F, 4.6F, HIT, ATTACK, USE);
        GOLDEN_SPEAR = spear("golden_spear", ToolMaterials.GOLD, 0.95F, 0.7F, 0.7F, 3.5F, 10.0F, 5.5F, 5.1F, 13.75F, 4.6F, HIT, ATTACK, USE);
        IRON_SPEAR = spear("iron_spear", ToolMaterials.IRON, 0.95F, 0.95F, 0.6F, 2.5F, 8.0F, 4.5F, 5.1F, 11.25F, 4.6F, HIT, ATTACK, USE);
        DIAMOND_SPEAR = spear("diamond_spear", ToolMaterials.DIAMOND, 1.05F, 1.075F, 0.5F, 3.0F, 7.5F, 4.0F, 5.1F, 10.0F, 4.6F, HIT, ATTACK, USE);
        NETHERITE_SPEAR = spear("netherite_spear", ToolMaterials.NETHERITE, 1.15F, 1.2F, 0.4F, 2.5F, 7.0F, 3.5F, 5.1F, 8.75F, 4.6F, HIT, ATTACK, USE);

        LUNGE = Registry.register(Registry.ENCHANTMENT, new Identifier("lunge"), new Lunge());
        SPEARED_MOBS = CriteriaAccessor.spears$register(new SpearedMobs());

        ServerPlayNetworking.registerGlobalReceiver(STAB_PACKET, (server, player, handler, buf, sender) -> server.execute(() -> {
            ItemStack stack = player.getMainHandStack();
            if (!player.isSpectator() && stack.getItem() instanceof SpearItem && player.getAttackCooldownProgress(0.5F) >= 0.8F) {
                ((SpearItem) stack.getItem()).stab(player, EquipmentSlot.MAINHAND);
                player.resetLastAttackedTicks();
            }
        }));
    }

    private static SoundEvent sound(String id) {
        Identifier identifier = new Identifier(id);
        return Registry.register(Registry.SOUND_EVENT, identifier, new SoundEvent(identifier));
    }

    private static Item spear(String id, ToolMaterial material, float swingSeconds, float damageMultiplier, float delaySeconds,
                              float dismountSeconds, float dismountSpeed, float knockbackSeconds, float knockbackSpeed,
                              float damageSeconds, float damageSpeed, SoundEvent hit, SoundEvent attack, SoundEvent use) {
        return Registry.register(Registry.ITEM, new Identifier(id), new SpearItem(material, (int) (swingSeconds * 20), damageMultiplier,
                delaySeconds, dismountSeconds, dismountSpeed, knockbackSeconds, knockbackSpeed, damageSeconds, damageSpeed, hit, attack, use));
    }

    private static void loadConfig() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("spears.properties");
        try {
            if (Files.exists(path)) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    CONFIG.load(reader);
                }
            } else {
                CONFIG.setProperty("lunge_hunger_cutoff", "true");
                CONFIG.setProperty("can_use_lunge_while_gliding", "false");
                CONFIG.setProperty("can_use_lunge_while_in_water", "false");
                try (Writer writer = Files.newBufferedWriter(path)) {
                    CONFIG.store(writer, "Backported Spears");
                }
            }
        } catch (IOException ignored) {
            // defaults apply
        }
    }
}
