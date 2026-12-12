package com.notunanancyowen.spears.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.ModelLoadingRegistry;
import net.minecraft.client.util.ModelIdentifier;

public class SpearsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLoadingRegistry.INSTANCE.registerModelProvider((manager, out) -> {
            for (String material : new String[]{"wooden", "stone", "golden", "iron", "diamond", "netherite"}) {
                out.accept(new ModelIdentifier("minecraft:" + material + "_spear_in_hand#inventory"));
            }
        });
    }
}
