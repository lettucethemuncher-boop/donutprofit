package com.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class DonutProfit implements ClientModInitializer {
    private static Config config;
    private static BalanceReader reader;

    /** Called by the mixin with the text above the hotbar. */
    public static void onActionBar(String text) {
        if (config != null) reader.onMessage(Minecraft.getInstance(), config, text, true);
    }

    @Override
    public void onInitializeClient() {
        reader = new BalanceReader();
        config = Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("donutprofit", "main"));
        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.donutprofit.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) {
                if (mc.screen == null) mc.setScreen(new EditScreen(config, reader));
            }
            reader.tick(mc, config);
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) ->
                reader.onMessage(Minecraft.getInstance(), config, message.getString(), overlay));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> reader.onJoin());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> config.save());

        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("donutprofit", "panel"), (graphics, delta) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (!config.showBox || mc.options.hideGui) return;
                    if (mc.screen instanceof EditScreen) return; // the menu draws it itself
                    Panel.draw(graphics, mc.font, config);
                });
    }
}
