package com.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class DonutProfit implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config config = Config.load();
        BalanceReader reader = new BalanceReader();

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
        ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> reader.onJoin());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> config.save());

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("donutprofit", "panel"), (graphics, delta) -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (!config.visible || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
                    if (mc.screen instanceof EditScreen) return; // the menu draws it itself
                    if (config.onlyDonut && !BalanceReader.onDonut(mc)) return;
                    Panel.draw(graphics, mc.font, config);
                });
    }
}
